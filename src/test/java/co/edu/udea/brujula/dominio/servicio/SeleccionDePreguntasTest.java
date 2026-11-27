package co.edu.udea.brujula.dominio.servicio;

import co.edu.udea.brujula.apoyo.Datos;
import co.edu.udea.brujula.dominio.modelo.Componente;
import co.edu.udea.brujula.dominio.modelo.Ejercicio;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Selección de las preguntas de un simulacro")
class SeleccionDePreguntasTest {

    private static final Componente ESTADISTICA = new Componente(3L, "Estadística", "Activo");

    @Test
    void la_cantidad_sale_de_la_duracion_y_no_pasa_del_banco() {
        assertEquals(22, SeleccionDePreguntas.cantidad(45, 2, 132));
        assertEquals(60, SeleccionDePreguntas.cantidad(120, 2, 132));
        assertEquals(10, SeleccionDePreguntas.cantidad(120, 2, 10));
    }

    @Test
    void reparte_las_preguntas_por_igual_entre_componentes_y_sin_repetir() {
        List<Ejercicio> banco = new ArrayList<>();
        long id = 1;
        for (Componente componente : List.of(Datos.ALGEBRA, Datos.GEOMETRIA, ESTADISTICA)) {
            for (int i = 0; i < 20; i++) {
                banco.add(Datos.ejercicioDe(id++, componente, i % 2 == 0 ? Datos.INTERPRETACION : Datos.ARGUMENTACION));
            }
        }

        List<Ejercicio> elegidas = SeleccionDePreguntas.elegir(banco, 22, new Random(7));

        assertEquals(22, elegidas.size());
        assertEquals(22, new HashSet<>(elegidas.stream().map(Ejercicio::id).toList()).size());
        Map<Long, Long> porComponente = elegidas.stream()
                .collect(Collectors.groupingBy(e -> e.componente().id(), Collectors.counting()));
        assertTrue(porComponente.values().stream().allMatch(n -> n == 7 || n == 8), porComponente.toString());
    }

    @Test
    void si_un_componente_tiene_pocos_completa_con_los_demas() {
        List<Ejercicio> banco = new ArrayList<>();
        banco.add(Datos.ejercicioDe(1L, ESTADISTICA, Datos.INTERPRETACION));
        for (long id = 2; id <= 11; id++) {
            banco.add(Datos.ejercicioDe(id, Datos.ALGEBRA, Datos.INTERPRETACION));
        }

        assertEquals(6, SeleccionDePreguntas.elegir(banco, 6, new Random(1)).size());
    }
}
