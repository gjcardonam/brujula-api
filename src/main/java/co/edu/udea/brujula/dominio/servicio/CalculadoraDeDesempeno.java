package co.edu.udea.brujula.dominio.servicio;

import co.edu.udea.brujula.dominio.modelo.Ejercicio;
import co.edu.udea.brujula.dominio.modelo.Intento;
import co.edu.udea.brujula.dominio.modelo.Opcion;
import co.edu.udea.brujula.dominio.modelo.Recomendacion;
import co.edu.udea.brujula.dominio.modelo.Simulacro;
import co.edu.udea.brujula.dominio.modelo.consulta.DesempenoPorArea;
import co.edu.udea.brujula.dominio.modelo.consulta.DetalleDeIntento;
import co.edu.udea.brujula.dominio.modelo.consulta.PreguntaCalificada;
import co.edu.udea.brujula.dominio.modelo.consulta.ResultadoDeSimulacro;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class CalculadoraDeDesempeno {

    private CalculadoraDeDesempeno() {
    }

    public static List<PreguntaCalificada> calificar(List<Intento> intentos, List<Ejercicio> preguntas) {
        List<PreguntaCalificada> calificadas = new ArrayList<>(intentos.stream()
                .map(CalculadoraDeDesempeno::calificada)
                .toList());
        Set<Long> respondidas = intentos.stream().map(i -> i.ejercicio().id()).collect(Collectors.toSet());
        preguntas.stream()
                .filter(pregunta -> !respondidas.contains(pregunta.id()))
                .map(pregunta -> new PreguntaCalificada(pregunta.componente().id(), pregunta.componente().nombre(),
                        pregunta.competencia().id(), pregunta.competencia().nombre(), false, false))
                .forEach(calificadas::add);
        return calificadas;
    }

    public static List<DesempenoPorArea> porComponente(List<Intento> intentos) {
        return porComponenteDe(calificar(intentos, List.of()));
    }

    public static List<DesempenoPorArea> porCompetencia(List<Intento> intentos) {
        return porCompetenciaDe(calificar(intentos, List.of()));
    }

    public static List<DesempenoPorArea> porComponenteDe(List<PreguntaCalificada> preguntas) {
        return agrupar(preguntas, PreguntaCalificada::idComponente, PreguntaCalificada::componente);
    }

    public static List<DesempenoPorArea> porCompetenciaDe(List<PreguntaCalificada> preguntas) {
        return agrupar(preguntas, PreguntaCalificada::idCompetencia, PreguntaCalificada::competencia);
    }

    public static ResultadoDeSimulacro resultadoDe(Simulacro simulacro, List<Intento> intentosDelSimulacro,
                                                   List<Ejercicio> preguntas, List<Recomendacion> recomendaciones) {
        List<PreguntaCalificada> calificadas = calificar(intentosDelSimulacro, preguntas);
        long total = calificadas.size();
        long respondidos = intentosDelSimulacro.size();
        long correctas = intentosDelSimulacro.stream().filter(Intento::correcto).count();
        List<DetalleDeIntento> detalle = new ArrayList<>(intentosDelSimulacro.stream()
                .map(CalculadoraDeDesempeno::detalleDe).toList());
        Set<Long> respondidas = intentosDelSimulacro.stream().map(i -> i.ejercicio().id())
                .collect(Collectors.toSet());
        preguntas.stream().filter(pregunta -> !respondidas.contains(pregunta.id()))
                .map(pregunta -> sinResponder(pregunta, simulacro.id()))
                .forEach(detalle::add);
        return new ResultadoDeSimulacro(simulacro.id(), simulacro.inicio(), simulacro.fin(),
                simulacro.duracion().minutos(), simulacro.tiempoUtilizadoSeg(), total, respondidos,
                total - respondidos, correctas, respondidos - correctas, Porcentajes.de(correctas, total),
                porComponenteDe(calificadas), porCompetenciaDe(calificadas), recomendaciones,
                GeneradorDeRecomendaciones.mensajeGeneral(respondidos, recomendaciones), detalle);
    }

    public static DetalleDeIntento detalleDe(Intento intento) {
        Ejercicio ejercicio = intento.ejercicio();
        Opcion elegida = intento.opcionSeleccionada();
        List<DetalleDeIntento.OpcionRevisada> opciones = ejercicio.opciones().stream()
                .sorted(Comparator.comparingInt(Opcion::orden))
                .map(o -> new DetalleDeIntento.OpcionRevisada(o.id(), o.letra(), o.texto(), o.imagen(),
                        o.id().equals(elegida.id()), o.correcta()))
                .toList();
        return new DetalleDeIntento(intento.id(), ejercicio.id(), ejercicio.numero(), ejercicio.enunciado(),
                ejercicio.imagen(), ejercicio.componente().nombre(), ejercicio.competencia().nombre(),
                ejercicio.nivel().nombre(), ejercicio.estado(), opciones, intento.correcto(),
                intento.nivelConfianza(), intento.respondidoEn(), elegida.retroalimentacionParaMostrar(),
                intento.tipoError() == null ? null : intento.tipoError().nombre(), intento.idSimulacro());
    }

    private static DetalleDeIntento sinResponder(Ejercicio ejercicio, Long idSimulacro) {
        List<DetalleDeIntento.OpcionRevisada> opciones = ejercicio.opciones().stream()
                .sorted(Comparator.comparingInt(Opcion::orden))
                .map(o -> new DetalleDeIntento.OpcionRevisada(o.id(), o.letra(), o.texto(), o.imagen(), false,
                        o.correcta()))
                .toList();
        String explicacion = ejercicio.opciones().stream().filter(Opcion::correcta).findFirst()
                .map(Opcion::retroalimentacionParaMostrar).orElse(null);
        return new DetalleDeIntento(null, ejercicio.id(), ejercicio.numero(), ejercicio.enunciado(),
                ejercicio.imagen(), ejercicio.componente().nombre(), ejercicio.competencia().nombre(),
                ejercicio.nivel().nombre(), ejercicio.estado(), opciones, false, 0, null, explicacion, null,
                idSimulacro, false);
    }

    private static PreguntaCalificada calificada(Intento intento) {
        Ejercicio ejercicio = intento.ejercicio();
        return new PreguntaCalificada(ejercicio.componente().id(), ejercicio.componente().nombre(),
                ejercicio.competencia().id(), ejercicio.competencia().nombre(), true, intento.correcto());
    }

    private static List<DesempenoPorArea> agrupar(List<PreguntaCalificada> preguntas,
                                                  Function<PreguntaCalificada, Long> clave,
                                                  Function<PreguntaCalificada, String> nombre) {
        Map<Long, String> nombres = new TreeMap<>();
        Map<Long, Long> totales = new TreeMap<>();
        Map<Long, Long> correctas = new TreeMap<>();
        for (PreguntaCalificada pregunta : preguntas) {
            Long id = clave.apply(pregunta);
            nombres.putIfAbsent(id, nombre.apply(pregunta));
            totales.merge(id, 1L, Long::sum);
            correctas.merge(id, pregunta.correcta() ? 1L : 0L, Long::sum);
        }
        return totales.keySet().stream()
                .map(id -> new DesempenoPorArea(id, nombres.get(id), totales.get(id), correctas.get(id),
                        Porcentajes.de(correctas.get(id), totales.get(id))))
                .toList();
    }
}
