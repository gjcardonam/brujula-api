package co.edu.udea.brujula.aplicacion.banco;

import co.edu.udea.brujula.dominio.puerto.entrada.BuscarSiguienteEjercicio;
import co.edu.udea.brujula.dominio.puerto.salida.EjercicioRepositorio;
import co.edu.udea.brujula.dominio.puerto.salida.ParametrosDelSistema;
import co.edu.udea.brujula.dominio.servicio.LimiteDeReintentos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class BusquedaDelSiguienteEjercicio implements BuscarSiguienteEjercicio {

    private final EjercicioRepositorio ejercicios;
    private final ParametrosDelSistema parametros;

    public BusquedaDelSiguienteEjercicio(EjercicioRepositorio ejercicios, ParametrosDelSistema parametros) {
        this.ejercicios = ejercicios;
        this.parametros = parametros;
    }

    @Override
    @Transactional(readOnly = true)
    public Siguiente buscar(Long idEstudiante, Long idEjercicioActual, Long idComponente, Long idCompetencia) {
        LimiteDeReintentos.Descanso descanso = LimiteDeReintentos.Descanso.segun(parametros);
        Optional<Long> siguiente = ejercicios.siguienteParaPractica(idEjercicioActual, idComponente, idCompetencia,
                idEstudiante, descanso);
        if (siguiente.isPresent()) {
            return new Siguiente(true, siguiente.get(), null);
        }
        boolean conFiltro = idComponente != null || idCompetencia != null;
        return new Siguiente(false, null, (conFiltro
                ? "Por ahora respondiste todos los ejercicios de este grupo. "
                : "Por ahora respondiste todos los ejercicios. ") + cuandoVuelven(descanso));
    }

    private static String cuandoVuelven(LimiteDeReintentos.Descanso descanso) {
        return "Los que fallaste vuelven en " + LimiteDeReintentos.enPalabras(descanso.horasTrasFallo())
                + " y los que acertaste, en " + LimiteDeReintentos.enPalabras(descanso.horasTrasAcierto()) + ".";
    }
}
