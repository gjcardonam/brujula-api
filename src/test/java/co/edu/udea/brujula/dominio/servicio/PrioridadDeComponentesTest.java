package co.edu.udea.brujula.dominio.servicio;

import co.edu.udea.brujula.apoyo.Datos;
import co.edu.udea.brujula.dominio.modelo.consulta.ComponentesDelBanco;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("Componente por el que conviene empezar")
class PrioridadDeComponentesTest {

    private static final List<ComponentesDelBanco.Conteo> BANCO = List.of(
            new ComponentesDelBanco.Conteo(1L, "Álgebra y cálculo", 44),
            new ComponentesDelBanco.Conteo(2L, "Geometría", 44),
            new ComponentesDelBanco.Conteo(3L, "Estadística", 44));

    @Test
    void con_historial_empieza_por_el_componente_sin_practicar_y_luego_por_el_de_menos_aciertos() {
        var intentos = List.of(
                Datos.intento(Datos.ALGEBRA, Datos.INTERPRETACION, true),
                Datos.intento(Datos.ALGEBRA, Datos.INTERPRETACION, false),
                Datos.intento(Datos.GEOMETRIA, Datos.INTERPRETACION, false));

        var orden = PrioridadDeComponentes.ordenar(BANCO, intentos, new Random(3));

        assertEquals(List.of(3L, 2L, 1L), orden.stream().map(PrioridadDeComponentes.Candidato::id).toList());
    }

    @Test
    void los_empates_se_resuelven_al_azar() {
        var intentos = List.of(
                Datos.intento(Datos.ALGEBRA, Datos.INTERPRETACION, false),
                Datos.intento(Datos.GEOMETRIA, Datos.INTERPRETACION, false));
        var soloDos = BANCO.subList(0, 2);

        var primeros = new java.util.HashSet<Long>();
        for (int semilla = 0; semilla < 20; semilla++) {
            primeros.add(PrioridadDeComponentes.ordenar(soloDos, intentos, new Random(semilla * 1_000_003L + 12_345L)).get(0).id());
        }

        assertEquals(java.util.Set.of(1L, 2L), primeros);
    }
}
