package co.edu.udea.brujula.dominio.servicio;

import co.edu.udea.brujula.apoyo.Datos;
import co.edu.udea.brujula.dominio.modelo.Ejercicio;
import co.edu.udea.brujula.dominio.modelo.Intento;
import co.edu.udea.brujula.dominio.modelo.Simulacro;
import co.edu.udea.brujula.dominio.modelo.consulta.DetalleDeIntento;
import co.edu.udea.brujula.dominio.modelo.consulta.ResultadoDeSimulacro;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

@DisplayName("Calificación de un simulacro con preguntas fijas")
class CalificacionDelSimulacroTest {

    @Test
    void las_preguntas_sin_responder_cuentan_como_incorrectas() {
        List<Ejercicio> preguntas = List.of(
                Datos.ejercicioDe(1L, Datos.ALGEBRA, Datos.INTERPRETACION),
                Datos.ejercicioDe(2L, Datos.ALGEBRA, Datos.ARGUMENTACION),
                Datos.ejercicioDe(3L, Datos.GEOMETRIA, Datos.INTERPRETACION),
                Datos.ejercicioDe(4L, Datos.GEOMETRIA, Datos.ARGUMENTACION));
        Simulacro simulacro = Simulacro.iniciar(7L, Datos.TREINTA_MINUTOS, Datos.AHORA, 4);
        simulacro.asignarId(1L);
        simulacro.finalizar(Datos.AHORA.plus(Duration.ofMinutes(5)));
        Ejercicio primero = preguntas.get(0);
        Intento acierto = Intento.nuevo(7L, primero, primero.opciones().get(0), 4, null, UUID.randomUUID(),
                Datos.AHORA, null, 1L);

        ResultadoDeSimulacro resultado = CalculadoraDeDesempeno.resultadoDe(simulacro, List.of(acierto), preguntas,
                List.of());

        assertEquals(4, resultado.totalPreguntas());
        assertEquals(1, resultado.respondidos());
        assertEquals(3, resultado.sinResponder());
        assertEquals(new BigDecimal("25.00"), resultado.porcentajeAciertos());
        assertEquals(new BigDecimal("50.00"), resultado.porComponente().get(0).porcentaje());
        assertEquals(new BigDecimal("0.00"), resultado.porComponente().get(1).porcentaje());
        assertEquals(4, resultado.detalle().size());
        assertFalse(resultado.detalle().get(3).respondida());
    }

    @Test
    void las_recomendaciones_incluyen_las_areas_que_quedaron_sin_responder() {
        List<Ejercicio> preguntas = List.of(
                Datos.ejercicioDe(1L, Datos.ALGEBRA, Datos.INTERPRETACION),
                Datos.ejercicioDe(2L, Datos.GEOMETRIA, Datos.INTERPRETACION));
        Ejercicio primero = preguntas.get(0);
        Intento acierto = Intento.nuevo(7L, primero, primero.opciones().get(0), 4, null, UUID.randomUUID(),
                Datos.AHORA, null, 1L);

        var recomendaciones = GeneradorDeRecomendaciones.generarDe(
                CalculadoraDeDesempeno.calificar(List.of(acierto), preguntas), 60);

        assertEquals(List.of("Geometría", "Interpretación y representación"),
                recomendaciones.stream().map(r -> r.area()).toList());
        DetalleDeIntento.OpcionRevisada ninguna = CalculadoraDeDesempeno.resultadoDe(
                Simulacro.iniciar(7L, Datos.TREINTA_MINUTOS, Datos.AHORA, 2), List.of(), preguntas, List.of())
                .detalle().get(0).opciones().get(0);
        assertFalse(ninguna.seleccionada());
    }
}
