package co.edu.udea.brujula.aplicacion.simulacro;

import co.edu.udea.brujula.dominio.excepcion.Conflicto;
import co.edu.udea.brujula.dominio.excepcion.DatosInvalidos;
import co.edu.udea.brujula.dominio.modelo.DuracionSimulacro;
import co.edu.udea.brujula.dominio.modelo.Ejercicio;
import co.edu.udea.brujula.dominio.modelo.Simulacro;
import co.edu.udea.brujula.dominio.modelo.consulta.EstadoDelSimulacro;
import co.edu.udea.brujula.dominio.puerto.entrada.IniciarSimulacro;
import co.edu.udea.brujula.dominio.puerto.salida.CatalogoRepositorio;
import co.edu.udea.brujula.dominio.puerto.salida.EjercicioRepositorio;
import co.edu.udea.brujula.dominio.puerto.salida.ParametrosDelSistema;
import co.edu.udea.brujula.dominio.puerto.salida.Reloj;
import co.edu.udea.brujula.dominio.puerto.salida.SimulacroRepositorio;
import co.edu.udea.brujula.dominio.servicio.CierreDeSimulacros;
import co.edu.udea.brujula.dominio.servicio.SeleccionDePreguntas;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Random;

@Service
public class InicioDeSimulacro implements IniciarSimulacro {

    private static final int MINUTOS_POR_PREGUNTA = 2;

    private final SimulacroRepositorio simulacros;
    private final EjercicioRepositorio ejercicios;
    private final CatalogoRepositorio catalogos;
    private final ParametrosDelSistema parametros;
    private final CierreDeSimulacros cierre;
    private final Reloj reloj;
    private final Random azar;

    @Autowired
    public InicioDeSimulacro(SimulacroRepositorio simulacros, EjercicioRepositorio ejercicios,
                             CatalogoRepositorio catalogos, ParametrosDelSistema parametros,
                             CierreDeSimulacros cierre, Reloj reloj) {
        this(simulacros, ejercicios, catalogos, parametros, cierre, reloj, new Random());
    }

    InicioDeSimulacro(SimulacroRepositorio simulacros, EjercicioRepositorio ejercicios,
                      CatalogoRepositorio catalogos, ParametrosDelSistema parametros, CierreDeSimulacros cierre,
                      Reloj reloj, Random azar) {
        this.simulacros = simulacros;
        this.ejercicios = ejercicios;
        this.catalogos = catalogos;
        this.parametros = parametros;
        this.cierre = cierre;
        this.reloj = reloj;
        this.azar = azar;
    }

    @Override
    @Transactional
    public EstadoDelSimulacro iniciar(Long idEstudiante, Long idDuracion) {
        if (idDuracion == null) {
            throw new DatosInvalidos(List.of("Debes seleccionar la duración del simulacro."));
        }
        DuracionSimulacro duracion = catalogos.duracion(idDuracion)
                .orElseThrow(() -> new DatosInvalidos("DURACION_INVALIDA",
                        "La duración seleccionada no está disponible."));
        Instant ahora = reloj.ahora();
        for (Simulacro abierto : simulacros.enCursoDe(idEstudiante)) {
            if (cierre.cerrarSiSeVencio(abierto, ahora).enCurso()) {
                throw new Conflicto("SIMULACRO_EN_CURSO",
                        "Ya tienes un simulacro en curso. Continúalo o finalízalo antes de iniciar otro.",
                        Map.of("idSimulacro", abierto.id()));
            }
        }
        List<Ejercicio> activos = ejercicios.activos();
        if (activos.isEmpty()) {
            throw new Conflicto("SIN_EJERCICIOS", "Aún no hay ejercicios disponibles para hacer un simulacro.");
        }
        int cantidad = SeleccionDePreguntas.cantidad(duracion.minutos(),
                parametros.entero(ParametrosDelSistema.MINUTOS_POR_PREGUNTA_SIMULACRO, MINUTOS_POR_PREGUNTA),
                activos.size());
        List<Ejercicio> preguntas = SeleccionDePreguntas.elegir(activos, cantidad, azar);
        Simulacro nuevo = simulacros.guardar(Simulacro.iniciar(idEstudiante, duracion, ahora, preguntas.size()));
        simulacros.guardarPreguntas(nuevo.id(), preguntas);
        return EstadoDelSimulacro.de(nuevo, ahora, 0, 0);
    }
}
