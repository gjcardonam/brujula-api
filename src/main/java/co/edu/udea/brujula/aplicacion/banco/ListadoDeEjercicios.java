package co.edu.udea.brujula.aplicacion.banco;

import co.edu.udea.brujula.dominio.modelo.Ejercicio;
import co.edu.udea.brujula.dominio.modelo.Pagina;
import co.edu.udea.brujula.dominio.modelo.consulta.TarjetaDeEjercicio;
import co.edu.udea.brujula.dominio.puerto.entrada.ListarEjercicios;
import co.edu.udea.brujula.dominio.puerto.salida.EjercicioRepositorio;
import co.edu.udea.brujula.dominio.puerto.salida.IntentoRepositorio;
import co.edu.udea.brujula.dominio.puerto.salida.ParametrosDelSistema;
import co.edu.udea.brujula.dominio.puerto.salida.Reloj;
import co.edu.udea.brujula.dominio.servicio.LimiteDeReintentos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;

@Service
public class ListadoDeEjercicios implements ListarEjercicios {

    private final EjercicioRepositorio ejercicios;
    private final IntentoRepositorio intentos;
    private final ParametrosDelSistema parametros;
    private final Reloj reloj;

    public ListadoDeEjercicios(EjercicioRepositorio ejercicios, IntentoRepositorio intentos,
                               ParametrosDelSistema parametros, Reloj reloj) {
        this.ejercicios = ejercicios;
        this.intentos = intentos;
        this.parametros = parametros;
        this.reloj = reloj;
    }

    @Override
    @Transactional(readOnly = true)
    public Pagina<TarjetaDeEjercicio> listar(Long idUsuario, boolean esAdministrador, Filtro filtro) {
        int tamano = parametros.entero(ParametrosDelSistema.TAMANO_PAGINA_BANCO, 20);
        Pagina<Ejercicio> encontrados = ejercicios.buscar(filtro.idComponente(), filtro.idCompetencia(),
                !esAdministrador, Math.max(0, filtro.pagina()), tamano);
        if (esAdministrador) {
            return encontrados.mapear(TarjetaDeEjercicio::de);
        }
        Map<Long, LimiteDeReintentos.Practica> practicas = intentos.practicasDe(idUsuario);
        LimiteDeReintentos.Descanso descanso = LimiteDeReintentos.Descanso.segun(parametros);
        Instant ahora = reloj.ahora();
        return encontrados.mapear(ejercicio -> {
            LimiteDeReintentos.Practica practica = practicas.getOrDefault(ejercicio.id(),
                    LimiteDeReintentos.Practica.sinIntentos());
            return TarjetaDeEjercicio.conPractica(ejercicio, practica.intentos(),
                    practica.ultimo() == null ? null : practica.ultimoCorrecto(),
                    LimiteDeReintentos.enDescansoHasta(practica, descanso, ahora));
        });
    }
}
