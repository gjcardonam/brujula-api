package co.edu.udea.brujula.aplicacion.banco;

import co.edu.udea.brujula.dominio.modelo.Intento;
import co.edu.udea.brujula.dominio.modelo.consulta.TarjetaDeEjercicio;
import co.edu.udea.brujula.dominio.puerto.entrada.SugerirEjercicio;
import co.edu.udea.brujula.dominio.puerto.salida.EjercicioRepositorio;
import co.edu.udea.brujula.dominio.puerto.salida.IntentoRepositorio;
import co.edu.udea.brujula.dominio.puerto.salida.ParametrosDelSistema;
import co.edu.udea.brujula.dominio.servicio.LimiteDeReintentos;
import co.edu.udea.brujula.dominio.servicio.PrioridadDeComponentes;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.Random;

@Service
public class SugerenciaDeEjercicio implements SugerirEjercicio {

    private final EjercicioRepositorio ejercicios;
    private final IntentoRepositorio intentos;
    private final ParametrosDelSistema parametros;
    private final Random azar;

    @Autowired
    public SugerenciaDeEjercicio(EjercicioRepositorio ejercicios, IntentoRepositorio intentos,
                                 ParametrosDelSistema parametros) {
        this(ejercicios, intentos, parametros, new Random());
    }

    SugerenciaDeEjercicio(EjercicioRepositorio ejercicios, IntentoRepositorio intentos,
                          ParametrosDelSistema parametros, Random azar) {
        this.ejercicios = ejercicios;
        this.intentos = intentos;
        this.parametros = parametros;
        this.azar = azar;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Sugerencia> sugerir(Long idEstudiante) {
        List<Intento> historial = intentos.deEstudiante(idEstudiante);
        LimiteDeReintentos.Descanso descanso = LimiteDeReintentos.Descanso.segun(parametros);
        List<PrioridadDeComponentes.Candidato> candidatos = PrioridadDeComponentes.ordenar(
                ejercicios.conteoPorComponente(true).componentes(), historial, azar);
        for (PrioridadDeComponentes.Candidato candidato : candidatos) {
            Optional<TarjetaDeEjercicio> tarjeta = ejercicios
                    .siguienteParaPractica(null, candidato.id(), null, idEstudiante, descanso)
                    .flatMap(ejercicios::porId)
                    .map(TarjetaDeEjercicio::de);
            if (tarjeta.isPresent()) {
                return Optional.of(new Sugerencia(tarjeta.get(), candidato.intentos(), candidato.porcentaje(),
                        historial.isEmpty()));
            }
        }
        return Optional.empty();
    }
}
