package co.edu.udea.brujula.dominio.servicio;

import co.edu.udea.brujula.apoyo.Datos;
import co.edu.udea.brujula.dominio.modelo.Ejercicio;
import co.edu.udea.brujula.dominio.modelo.Intento;
import co.edu.udea.brujula.dominio.modelo.consulta.ComponentesDelBanco;
import co.edu.udea.brujula.dominio.modelo.consulta.Progreso;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

@DisplayName("Progreso del estudiante")
class CalculadoraDeProgresoTest {

    private static final Instant LUNES = Instant.parse("2026-11-23T15:00:00Z");
    private static final List<ComponentesDelBanco.Conteo> COMPONENTES = List.of(
            new ComponentesDelBanco.Conteo(1L, "Álgebra y cálculo", 44));

    private static Intento intento(long idEjercicio, boolean correcto, int confianza, Instant cuando) {
        Ejercicio ejercicio = Datos.ejercicioDe(idEjercicio, Datos.ALGEBRA, Datos.INTERPRETACION);
        return Intento.nuevo(7L, ejercicio, ejercicio.opciones().get(correcto ? 0 : 1), confianza, null,
                UUID.randomUUID(), cuando, null, null);
    }

    private static Progreso.Logro logro(Progreso progreso, String clave) {
        return progreso.logros().stream().filter(l -> l.clave().equals(clave)).findFirst().orElseThrow();
    }

    @Test
    void cuenta_la_racha_de_dias_seguidos_hasta_hoy() {
        List<Intento> intentos = List.of(
                intento(1, true, 3, LUNES),
                intento(2, true, 3, LUNES.plus(Duration.ofDays(1))),
                intento(3, false, 3, LUNES.plus(Duration.ofDays(2))));

        Progreso progreso = CalculadoraDeProgreso.calcular(intentos, List.of(), COMPONENTES,
                LUNES.plus(Duration.ofDays(2)));

        assertEquals(3, progreso.actividad().rachaActual());
        assertEquals(3, progreso.actividad().diasEstaSemana());
        assertNotNull(logro(progreso, "dias-3").obtenidoEn());
        assertNull(logro(progreso, "dias-7").obtenidoEn());
        assertEquals(3, logro(progreso, "dias-7").progreso());
    }

    @Test
    void reconoce_cuando_acierta_un_ejercicio_que_habia_fallado() {
        List<Intento> intentos = List.of(
                intento(1, false, 2, LUNES),
                intento(1, true, 5, LUNES.plus(Duration.ofDays(1))));

        Progreso progreso = CalculadoraDeProgreso.calcular(intentos, List.of(), COMPONENTES, LUNES);

        assertEquals(LUNES.plus(Duration.ofDays(1)), logro(progreso, "segunda-oportunidad").obtenidoEn());
        assertEquals(1, progreso.confianza().seguro());
        assertEquals(1, progreso.confianza().seguroCorrectas());
        assertEquals(1, progreso.confianza().dudando());
        assertEquals(0, progreso.confianza().dudandoCorrectas());
    }

    @Test
    void lleva_la_cuenta_de_aciertos_seguidos_y_por_componente() {
        List<Intento> intentos = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            intentos.add(intento(i + 1, true, 3, LUNES.plus(Duration.ofMinutes(i))));
        }

        Progreso progreso = CalculadoraDeProgreso.calcular(intentos, List.of(), COMPONENTES, LUNES);

        assertEquals(LUNES.plus(Duration.ofMinutes(4)), logro(progreso, "seguidas-5").obtenidoEn());
        assertEquals(6, logro(progreso, "seguidas-10").progreso());
        assertEquals(6, logro(progreso, "componente-1").progreso());
        assertEquals(20, logro(progreso, "componente-1").meta());
        assertEquals(1, progreso.mapa().size());
    }

    @Test
    void cada_casilla_del_mapa_tiene_su_nivel_con_la_regla_de_dominio() {
        List<Intento> dos = List.of(intento(1, true, 3, LUNES), intento(2, true, 3, LUNES.plus(Duration.ofMinutes(1))));
        assertEquals(Progreso.Celda.EXPLORANDO,
                CalculadoraDeProgreso.calcular(dos, List.of(), COMPONENTES, LUNES).mapa().get(0).nivel());

        List<Intento> fallaAlInicio = new ArrayList<>();
        fallaAlInicio.add(intento(1, false, 3, LUNES));
        fallaAlInicio.add(intento(2, false, 3, LUNES.plus(Duration.ofMinutes(1))));
        for (int i = 0; i < 4; i++) {
            fallaAlInicio.add(intento(3 + i, true, 3, LUNES.plus(Duration.ofMinutes(2 + i))));
        }
        assertEquals(Progreso.Celda.DOMINADA,
                CalculadoraDeProgreso.calcular(fallaAlInicio, List.of(), COMPONENTES, LUNES).mapa().get(0).nivel());

        List<Intento> pocos = List.of(intento(1, true, 3, LUNES), intento(2, false, 3, LUNES.plus(Duration.ofMinutes(1))),
                intento(3, false, 3, LUNES.plus(Duration.ofMinutes(2))));
        assertEquals(Progreso.Celda.POR_REFORZAR,
                CalculadoraDeProgreso.calcular(pocos, List.of(), COMPONENTES, LUNES).mapa().get(0).nivel());

        List<Intento> mitad = List.of(intento(1, true, 3, LUNES), intento(2, false, 3, LUNES.plus(Duration.ofMinutes(1))),
                intento(3, true, 3, LUNES.plus(Duration.ofMinutes(2))), intento(4, false, 3, LUNES.plus(Duration.ofMinutes(3))));
        assertEquals(Progreso.Celda.EN_CAMINO,
                CalculadoraDeProgreso.calcular(mitad, List.of(), COMPONENTES, LUNES).mapa().get(0).nivel());
    }

    @Test
    void el_perfil_compara_esta_semana_con_la_semana_pasada() {
        Instant hoy = LUNES.plus(Duration.ofDays(30));
        List<Intento> intentos = List.of(
                intento(9, true, 3, LUNES),
                intento(1, false, 3, hoy.minus(Duration.ofDays(10))), intento(2, false, 3, hoy.minus(Duration.ofDays(9))),
                intento(3, true, 3, hoy.minus(Duration.ofDays(2))), intento(4, true, 3, hoy.minus(Duration.ofDays(1))));

        Progreso.Area algebra = CalculadoraDeProgreso.calcular(intentos, List.of(), COMPONENTES, hoy).perfil().stream()
                .filter(a -> a.tipo().equals(Progreso.COMPONENTE)).findFirst().orElseThrow();

        assertEquals(0, algebra.antes().signum());
        assertEquals(100, algebra.ahora().intValue());
        assertEquals(2, algebra.intentosAhora());
        assertEquals(2, algebra.intentosAntes());
    }
}
