package co.edu.udea.brujula.dominio.servicio;

import co.edu.udea.brujula.dominio.modelo.Intento;
import co.edu.udea.brujula.dominio.modelo.Simulacro;
import co.edu.udea.brujula.dominio.modelo.consulta.ComponentesDelBanco;
import co.edu.udea.brujula.dominio.modelo.consulta.DesempenoPorArea;
import co.edu.udea.brujula.dominio.modelo.consulta.Progreso;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

public final class CalculadoraDeProgreso {

    public static final ZoneId ZONA = ZoneId.of("America/Bogota");
    private static final int CONFIANZA_SEGURA = 4;
    private static final int CONFIANZA_DUDOSA = 2;
    private static final int CONFIANZA_MAXIMA = 5;
    private static final int ACIERTOS_POR_COMPONENTE = 20;
    private static final int VENTANA_DE_DOMINIO = 5;
    private static final int MINIMO_PARA_DOMINAR = 3;
    private static final int UMBRAL_DE_DOMINIO = 70;
    private static final int UMBRAL_POR_REFORZAR = 40;
    private static final int DIAS_POR_SEMANA = 7;

    private CalculadoraDeProgreso() {
    }

    public static Progreso calcular(List<Intento> intentos, List<Simulacro> finalizados,
                                    List<ComponentesDelBanco.Conteo> componentes, Instant ahora) {
        List<Intento> enOrden = intentos.stream()
                .sorted(Comparator.comparing(Intento::respondidoEn).thenComparing(i -> i.id() == null ? 0 : i.id()))
                .toList();
        List<Progreso.PuntoDeSimulacro> puntos = puntosDeSimulacro(enOrden, finalizados);
        return new Progreso(mapa(enOrden), actividad(enOrden, ahora), confianza(enOrden), puntos,
                logros(enOrden, finalizados, puntos, componentes), perfil(enOrden, ahora));
    }

    private static List<Progreso.Celda> mapa(List<Intento> intentos) {
        Map<String, List<Intento>> porCelda = intentos.stream().collect(Collectors.groupingBy(
                i -> i.ejercicio().componente().id() + "-" + i.ejercicio().competencia().id(), TreeMap::new,
                Collectors.toList()));
        return porCelda.values().stream().map(grupo -> {
            Intento muestra = grupo.get(0);
            long correctas = grupo.stream().filter(Intento::correcto).count();
            return new Progreso.Celda(muestra.ejercicio().componente().id(), muestra.ejercicio().componente().nombre(),
                    muestra.ejercicio().competencia().id(), muestra.ejercicio().competencia().nombre(),
                    grupo.size(), correctas, Porcentajes.de(correctas, grupo.size()), nivelDe(grupo));
        }).toList();
    }

    private static List<Progreso.Area> perfil(List<Intento> intentos, Instant ahora) {
        Instant corte = ahora.minus(java.time.Duration.ofDays(DIAS_POR_SEMANA));
        Instant inicioAnterior = corte.minus(java.time.Duration.ofDays(DIAS_POR_SEMANA));
        List<Intento> recientes = intentos.stream().filter(i -> !i.respondidoEn().isBefore(corte)).toList();
        List<Intento> anteriores = intentos.stream()
                .filter(i -> i.respondidoEn().isBefore(corte) && !i.respondidoEn().isBefore(inicioAnterior)).toList();
        List<Progreso.Area> areas = new ArrayList<>();
        agregarAreas(areas, Progreso.COMPONENTE, CalculadoraDeDesempeno.porComponente(intentos),
                CalculadoraDeDesempeno.porComponente(recientes), CalculadoraDeDesempeno.porComponente(anteriores));
        agregarAreas(areas, Progreso.COMPETENCIA, CalculadoraDeDesempeno.porCompetencia(intentos),
                CalculadoraDeDesempeno.porCompetencia(recientes), CalculadoraDeDesempeno.porCompetencia(anteriores));
        return areas;
    }

    private static void agregarAreas(List<Progreso.Area> destino, String tipo, List<DesempenoPorArea> todas,
                                     List<DesempenoPorArea> recientes, List<DesempenoPorArea> anteriores) {
        for (DesempenoPorArea area : todas) {
            DesempenoPorArea ahora = buscar(recientes, area.id());
            DesempenoPorArea antes = buscar(anteriores, area.id());
            destino.add(new Progreso.Area(tipo, area.id(), area.nombre(),
                    ahora == null ? 0 : ahora.intentos(), ahora == null ? null : ahora.porcentaje(),
                    antes == null ? 0 : antes.intentos(), antes == null ? null : antes.porcentaje()));
        }
    }

    private static DesempenoPorArea buscar(List<DesempenoPorArea> areas, Long id) {
        return areas.stream().filter(a -> a.id().equals(id)).findFirst().orElse(null);
    }

    private static String nivelDe(List<Intento> enOrden) {
        if (enOrden.size() < MINIMO_PARA_DOMINAR) return Progreso.Celda.EXPLORANDO;
        List<Boolean> recientes = enOrden.subList(Math.max(0, enOrden.size() - VENTANA_DE_DOMINIO), enOrden.size())
                .stream().map(Intento::correcto).toList().reversed();
        if (ClasificadorDeError.dominaElArea(recientes,
                new ClasificadorDeError.Ventana(VENTANA_DE_DOMINIO, MINIMO_PARA_DOMINAR, UMBRAL_DE_DOMINIO))) {
            return Progreso.Celda.DOMINADA;
        }
        long aciertos = recientes.stream().filter(Boolean::booleanValue).count();
        return aciertos * 100 < (long) UMBRAL_POR_REFORZAR * recientes.size()
                ? Progreso.Celda.POR_REFORZAR : Progreso.Celda.EN_CAMINO;
    }

    private static Progreso.Actividad actividad(List<Intento> intentos, Instant ahora) {
        TreeSet<LocalDate> dias = intentos.stream().map(i -> dia(i.respondidoEn()))
                .collect(Collectors.toCollection(TreeSet::new));
        LocalDate hoy = dia(ahora);
        LocalDate cursor = dias.contains(hoy) ? hoy : hoy.minusDays(1);
        int actual = 0;
        while (dias.contains(cursor)) {
            actual++;
            cursor = cursor.minusDays(1);
        }
        LocalDate lunes = hoy.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        long estaSemana = intentos.stream().filter(i -> !dia(i.respondidoEn()).isBefore(lunes)).count();
        long diasEstaSemana = dias.stream().filter(d -> !d.isBefore(lunes) && !d.isAfter(hoy)).count();
        return new Progreso.Actividad(actual, mejorRacha(dias), estaSemana, diasEstaSemana);
    }

    private static int mejorRacha(TreeSet<LocalDate> dias) {
        int mejor = 0;
        int seguidos = 0;
        LocalDate anterior = null;
        for (LocalDate d : dias) {
            seguidos = anterior != null && anterior.plusDays(1).equals(d) ? seguidos + 1 : 1;
            mejor = Math.max(mejor, seguidos);
            anterior = d;
        }
        return mejor;
    }

    private static Progreso.Confianza confianza(List<Intento> intentos) {
        List<Intento> seguro = intentos.stream().filter(i -> i.nivelConfianza() >= CONFIANZA_SEGURA).toList();
        List<Intento> dudando = intentos.stream().filter(i -> i.nivelConfianza() <= CONFIANZA_DUDOSA).toList();
        return new Progreso.Confianza(seguro.size(), seguro.stream().filter(Intento::correcto).count(),
                dudando.size(), dudando.stream().filter(Intento::correcto).count());
    }

    private static List<Progreso.PuntoDeSimulacro> puntosDeSimulacro(List<Intento> intentos,
                                                                    List<Simulacro> finalizados) {
        Map<Long, List<Intento>> porSimulacro = intentos.stream().filter(Intento::fueEnSimulacro)
                .collect(Collectors.groupingBy(Intento::idSimulacro));
        List<Progreso.PuntoDeSimulacro> puntos = new ArrayList<>();
        finalizados.stream().sorted(Comparator.comparing(Simulacro::inicio)).forEach(simulacro -> {
            List<Intento> respondidos = porSimulacro.getOrDefault(simulacro.id(), List.of());
            long total = simulacro.tienePreguntasFijas() ? simulacro.totalPreguntas() : respondidos.size();
            if (total == 0) return;
            long correctas = respondidos.stream().filter(Intento::correcto).count();
            puntos.add(new Progreso.PuntoDeSimulacro(simulacro.id(),
                    simulacro.fin() == null ? simulacro.inicio() : simulacro.fin(), total, correctas,
                    Porcentajes.de(correctas, total)));
        });
        return puntos;
    }

    private static List<Progreso.Logro> logros(List<Intento> intentos, List<Simulacro> finalizados,
                                               List<Progreso.PuntoDeSimulacro> puntos,
                                               List<ComponentesDelBanco.Conteo> componentes) {
        List<Progreso.Logro> logros = new ArrayList<>();
        logros.add(porCantidad("primer-ejercicio", "Primer ejercicio", "Responde tu primer ejercicio.", intentos, 1));
        logros.add(porCantidad("ejercicios-50", "50 ejercicios", "Responde 50 ejercicios.", intentos, 50));
        logros.add(porCantidad("ejercicios-100", "100 ejercicios", "Responde 100 ejercicios.", intentos, 100));
        logros.add(seguidas("seguidas-5", "5 seguidas", "Acierta 5 ejercicios seguidos.", intentos, 5));
        logros.add(seguidas("seguidas-10", "10 seguidas", "Acierta 10 ejercicios seguidos.", intentos, 10));
        logros.add(diasSeguidos("dias-3", "3 días seguidos", "Practica 3 días seguidos.", intentos, 3));
        logros.add(diasSeguidos("dias-7", "Una semana seguida", "Practica 7 días seguidos.", intentos, 7));
        logros.add(segundaOportunidad(intentos));
        logros.add(seguroYBien(intentos));
        logros.add(primerSimulacro(finalizados));
        logros.add(porPorcentaje("simulacro-60", "60 en un simulacro", "Saca 60 % o más en un simulacro.",
                puntos, 60));
        logros.add(porPorcentaje("simulacro-100", "Simulacro perfecto",
                "Acierta todas las preguntas de un simulacro.", puntos, 100));
        componentes.stream().sorted(Comparator.comparing(ComponentesDelBanco.Conteo::id))
                .forEach(componente -> logros.add(aciertosEn(componente, intentos)));
        return logros;
    }

    private static Progreso.Logro porCantidad(String clave, String nombre, String descripcion,
                                              List<Intento> intentos, int meta) {
        Instant fecha = intentos.size() >= meta ? intentos.get(meta - 1).respondidoEn() : null;
        return new Progreso.Logro(clave, nombre, descripcion, Math.min(meta, intentos.size()), meta, fecha);
    }

    private static Progreso.Logro seguidas(String clave, String nombre, String descripcion, List<Intento> intentos,
                                           int meta) {
        int seguidas = 0;
        int mejor = 0;
        Instant fecha = null;
        for (Intento intento : intentos) {
            seguidas = intento.correcto() ? seguidas + 1 : 0;
            mejor = Math.max(mejor, seguidas);
            if (fecha == null && seguidas >= meta) fecha = intento.respondidoEn();
        }
        return new Progreso.Logro(clave, nombre, descripcion, Math.min(meta, mejor), meta, fecha);
    }

    private static Progreso.Logro diasSeguidos(String clave, String nombre, String descripcion,
                                               List<Intento> intentos, int meta) {
        Map<LocalDate, Instant> primeroDelDia = new LinkedHashMap<>();
        intentos.forEach(i -> primeroDelDia.putIfAbsent(dia(i.respondidoEn()), i.respondidoEn()));
        int seguidos = 0;
        int mejor = 0;
        Instant fecha = null;
        LocalDate anterior = null;
        for (Map.Entry<LocalDate, Instant> entrada : primeroDelDia.entrySet()) {
            seguidos = anterior != null && anterior.plusDays(1).equals(entrada.getKey()) ? seguidos + 1 : 1;
            mejor = Math.max(mejor, seguidos);
            if (fecha == null && seguidos >= meta) fecha = entrada.getValue();
            anterior = entrada.getKey();
        }
        return new Progreso.Logro(clave, nombre, descripcion, Math.min(meta, mejor), meta, fecha);
    }

    private static Progreso.Logro segundaOportunidad(List<Intento> intentos) {
        Set<Long> fallados = new HashSet<>();
        Instant fecha = null;
        for (Intento intento : intentos) {
            Long id = intento.ejercicio().id();
            if (intento.correcto() && fallados.contains(id)) {
                fecha = intento.respondidoEn();
                break;
            }
            if (!intento.correcto()) fallados.add(id);
        }
        return new Progreso.Logro("segunda-oportunidad", "Segunda oportunidad",
                "Acierta un ejercicio que antes habías fallado.", fecha == null ? 0 : 1, 1, fecha);
    }

    private static Progreso.Logro seguroYBien(List<Intento> intentos) {
        int meta = 10;
        int cuenta = 0;
        Instant fecha = null;
        for (Intento intento : intentos) {
            if (intento.correcto() && intento.nivelConfianza() == CONFIANZA_MAXIMA) {
                cuenta++;
                if (cuenta == meta) fecha = intento.respondidoEn();
            }
        }
        return new Progreso.Logro("seguro-y-bien", "Seguro y bien",
                "Acierta 10 ejercicios marcando «Seguro».", Math.min(meta, cuenta), meta, fecha);
    }

    private static Progreso.Logro primerSimulacro(List<Simulacro> finalizados) {
        Instant fecha = finalizados.stream().map(s -> s.fin() == null ? s.inicio() : s.fin())
                .min(Comparator.naturalOrder()).orElse(null);
        return new Progreso.Logro("primer-simulacro", "Primer simulacro", "Termina tu primer simulacro.",
                fecha == null ? 0 : 1, 1, fecha);
    }

    private static Progreso.Logro porPorcentaje(String clave, String nombre, String descripcion,
                                                List<Progreso.PuntoDeSimulacro> puntos, int meta) {
        BigDecimal objetivo = BigDecimal.valueOf(meta);
        Instant fecha = puntos.stream().filter(p -> p.porcentaje().compareTo(objetivo) >= 0)
                .map(Progreso.PuntoDeSimulacro::fecha).findFirst().orElse(null);
        long mejor = puntos.stream().map(Progreso.PuntoDeSimulacro::porcentaje).max(Comparator.naturalOrder())
                .map(BigDecimal::longValue).orElse(0L);
        return new Progreso.Logro(clave, nombre, descripcion, Math.min(meta, mejor), meta, fecha);
    }

    private static Progreso.Logro aciertosEn(ComponentesDelBanco.Conteo componente, List<Intento> intentos) {
        int cuenta = 0;
        Instant fecha = null;
        for (Intento intento : intentos) {
            if (intento.correcto() && intento.ejercicio().componente().id().equals(componente.id())) {
                cuenta++;
                if (cuenta == ACIERTOS_POR_COMPONENTE) fecha = intento.respondidoEn();
            }
        }
        return new Progreso.Logro("componente-" + componente.id(), componente.nombre(),
                "Acierta " + ACIERTOS_POR_COMPONENTE + " ejercicios de " + componente.nombre() + ".",
                Math.min(ACIERTOS_POR_COMPONENTE, cuenta), ACIERTOS_POR_COMPONENTE, fecha);
    }

    private static LocalDate dia(Instant instante) {
        return instante.atZone(ZONA).toLocalDate();
    }
}
