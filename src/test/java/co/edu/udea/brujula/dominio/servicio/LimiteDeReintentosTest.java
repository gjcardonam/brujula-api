package co.edu.udea.brujula.dominio.servicio;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

@DisplayName("Descanso de un ejercicio de práctica")
class LimiteDeReintentosTest {

    private static final Instant RESPONDIDO = Instant.parse("2026-11-27T15:00:00Z");
    private static final LimiteDeReintentos.Descanso DESCANSO = new LimiteDeReintentos.Descanso(24, 168);

    @Test
    void un_ejercicio_sin_intentos_esta_disponible() {
        assertNull(LimiteDeReintentos.enDescansoHasta(LimiteDeReintentos.Practica.sinIntentos(), DESCANSO,
                RESPONDIDO));
    }

    @Test
    void si_lo_fallo_descansa_un_dia() {
        var practica = new LimiteDeReintentos.Practica(1, RESPONDIDO, false);

        assertEquals(RESPONDIDO.plus(Duration.ofHours(24)),
                LimiteDeReintentos.enDescansoHasta(practica, DESCANSO, RESPONDIDO.plus(Duration.ofHours(1))));
        assertNull(LimiteDeReintentos.enDescansoHasta(practica, DESCANSO, RESPONDIDO.plus(Duration.ofHours(24))));
    }

    @Test
    void si_lo_acerto_descansa_una_semana_y_nunca_se_cierra() {
        var practica = new LimiteDeReintentos.Practica(9, RESPONDIDO, true);

        assertEquals(RESPONDIDO.plus(Duration.ofDays(7)),
                LimiteDeReintentos.enDescansoHasta(practica, DESCANSO, RESPONDIDO.plus(Duration.ofDays(6))));
        assertNull(LimiteDeReintentos.enDescansoHasta(practica, DESCANSO, RESPONDIDO.plus(Duration.ofDays(7))));
    }

    @Test
    void describe_las_horas_en_palabras() {
        assertEquals("un día", LimiteDeReintentos.enPalabras(24));
        assertEquals("7 días", LimiteDeReintentos.enPalabras(168));
        assertEquals("12 horas", LimiteDeReintentos.enPalabras(12));
    }
}
