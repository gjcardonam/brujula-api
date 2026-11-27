package co.edu.udea.brujula.dominio.servicio;

import co.edu.udea.brujula.dominio.modelo.Ejercicio;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.stream.Collectors;

public final class SeleccionDePreguntas {

    private SeleccionDePreguntas() {
    }

    public static int cantidad(int duracionMinutos, int minutosPorPregunta, int disponibles) {
        int segunElTiempo = Math.max(1, duracionMinutos / Math.max(1, minutosPorPregunta));
        return Math.min(disponibles, segunElTiempo);
    }

    public static List<Ejercicio> elegir(List<Ejercicio> activos, int cantidad, Random azar) {
        Map<Long, List<Ejercicio>> porComponente = activos.stream()
                .collect(Collectors.groupingBy(e -> e.componente().id(), TreeMap::new, Collectors.toList()));
        List<Deque<Ejercicio>> filas = new ArrayList<>();
        porComponente.values().forEach(grupo -> filas.add(new ArrayDeque<>(alternarCompetencias(grupo, azar))));
        Collections.shuffle(filas, azar);

        List<Ejercicio> elegidos = new ArrayList<>();
        while (elegidos.size() < cantidad && filas.stream().anyMatch(fila -> !fila.isEmpty())) {
            for (Deque<Ejercicio> fila : filas) {
                if (elegidos.size() < cantidad && !fila.isEmpty()) {
                    elegidos.add(fila.poll());
                }
            }
        }
        Collections.shuffle(elegidos, azar);
        return elegidos;
    }

    private static List<Ejercicio> alternarCompetencias(List<Ejercicio> grupo, Random azar) {
        Map<Long, List<Ejercicio>> porCompetencia = grupo.stream()
                .collect(Collectors.groupingBy(e -> e.competencia().id(), TreeMap::new, Collectors.toList()));
        List<Deque<Ejercicio>> filas = new ArrayList<>();
        porCompetencia.values().forEach(lista -> {
            List<Ejercicio> mezclada = new ArrayList<>(lista);
            Collections.shuffle(mezclada, azar);
            filas.add(new ArrayDeque<>(mezclada));
        });
        Collections.shuffle(filas, azar);
        List<Ejercicio> alternados = new ArrayList<>();
        while (filas.stream().anyMatch(fila -> !fila.isEmpty())) {
            filas.forEach(fila -> {
                if (!fila.isEmpty()) alternados.add(fila.poll());
            });
        }
        return alternados;
    }
}
