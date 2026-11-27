package co.edu.udea.brujula.aplicacion.simulacro;

import co.edu.udea.brujula.apoyo.Datos;
import co.edu.udea.brujula.apoyo.dobles.IntentosEnMemoria;
import co.edu.udea.brujula.apoyo.dobles.ParametrosEnMemoria;
import co.edu.udea.brujula.apoyo.dobles.RelojFijo;
import co.edu.udea.brujula.apoyo.dobles.SimulacrosEnMemoria;
import co.edu.udea.brujula.dominio.excepcion.Conflicto;
import co.edu.udea.brujula.dominio.excepcion.NoEncontrado;
import co.edu.udea.brujula.dominio.modelo.Simulacro;
import co.edu.udea.brujula.dominio.servicio.CierreDeSimulacros;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Descarte de un simulacro en curso")
class DescarteDeSimulacroTest {

    private static final Long ESTUDIANTE = 7L;

    private final SimulacrosEnMemoria simulacros = new SimulacrosEnMemoria();
    private final IntentosEnMemoria intentos = new IntentosEnMemoria();
    private final RelojFijo reloj = new RelojFijo();
    private final DescarteDeSimulacro descarte = new DescarteDeSimulacro(simulacros,
            new CierreDeSimulacros(simulacros, intentos, new ParametrosEnMemoria()), reloj);

    @Test
    void borra_el_simulacro_en_curso_del_estudiante() {
        Simulacro simulacro = simulacros.guardar(Simulacro.iniciar(ESTUDIANTE, Datos.TREINTA_MINUTOS, reloj.ahora(), 15));

        descarte.descartar(ESTUDIANTE, simulacro.id());

        assertTrue(simulacros.todos().isEmpty());
    }

    @Test
    void no_descarta_uno_que_ya_termino_por_tiempo() {
        Simulacro simulacro = simulacros.guardar(Simulacro.iniciar(ESTUDIANTE, Datos.TREINTA_MINUTOS, reloj.ahora(), 15));
        reloj.avanzar(Duration.ofMinutes(31));

        Conflicto error = assertThrows(Conflicto.class, () -> descarte.descartar(ESTUDIANTE, simulacro.id()));

        assertEquals("SIMULACRO_FINALIZADO", error.codigo());
        assertEquals(1, simulacros.todos().size());
    }

    @Test
    void no_descarta_el_simulacro_de_otro_estudiante() {
        Simulacro simulacro = simulacros.guardar(Simulacro.iniciar(ESTUDIANTE, Datos.TREINTA_MINUTOS, reloj.ahora(), 15));

        assertThrows(NoEncontrado.class, () -> descarte.descartar(8L, simulacro.id()));
    }
}
