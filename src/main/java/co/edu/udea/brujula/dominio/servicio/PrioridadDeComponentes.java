package co.edu.udea.brujula.dominio.servicio;

import co.edu.udea.brujula.dominio.modelo.Intento;
import co.edu.udea.brujula.dominio.modelo.consulta.ComponentesDelBanco;
import co.edu.udea.brujula.dominio.modelo.consulta.DesempenoPorArea;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class PrioridadDeComponentes {

    private PrioridadDeComponentes() {
    }

    public record Candidato(Long id, String nombre, long intentos, BigDecimal porcentaje) {

        public boolean sinPracticar() {
            return intentos == 0;
        }
    }

    public static List<Candidato> ordenar(List<ComponentesDelBanco.Conteo> componentes, List<Intento> intentos,
                                          Random azar) {
        Map<Long, DesempenoPorArea> desempeno = CalculadoraDeDesempeno.porComponente(intentos).stream()
                .collect(Collectors.toMap(DesempenoPorArea::id, Function.identity()));
        List<Candidato> candidatos = new ArrayList<>(componentes.stream()
                .filter(componente -> componente.cantidad() > 0)
                .map(componente -> {
                    DesempenoPorArea area = desempeno.get(componente.id());
                    return area == null
                            ? new Candidato(componente.id(), componente.nombre(), 0, null)
                            : new Candidato(componente.id(), componente.nombre(), area.intentos(), area.porcentaje());
                })
                .toList());
        Collections.shuffle(candidatos, azar);
        if (!intentos.isEmpty()) {
            candidatos.sort(Comparator.comparing(PrioridadDeComponentes::clave));
        }
        return candidatos;
    }

    private static BigDecimal clave(Candidato candidato) {
        return candidato.sinPracticar() ? BigDecimal.valueOf(-1) : candidato.porcentaje();
    }
}
