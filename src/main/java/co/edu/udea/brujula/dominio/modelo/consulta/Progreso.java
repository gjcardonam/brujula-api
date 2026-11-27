package co.edu.udea.brujula.dominio.modelo.consulta;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record Progreso(List<Celda> mapa, Actividad actividad, Confianza confianza,
                       List<PuntoDeSimulacro> simulacros, List<Logro> logros, List<Area> perfil) {

    public static final String COMPONENTE = "COMPONENTE";
    public static final String COMPETENCIA = "COMPETENCIA";

    public record Area(String tipo, Long id, String nombre, long intentosAhora, BigDecimal ahora,
                       long intentosAntes, BigDecimal antes) {
    }

    public record Celda(Long idComponente, String componente, Long idCompetencia, String competencia,
                        long intentos, long correctas, BigDecimal porcentaje, String nivel) {

        public static final String EXPLORANDO = "EXPLORANDO";
        public static final String POR_REFORZAR = "POR_REFORZAR";
        public static final String EN_CAMINO = "EN_CAMINO";
        public static final String DOMINADA = "DOMINADA";
    }

    public record Actividad(int rachaActual, int mejorRacha, long ejerciciosEstaSemana, long diasEstaSemana) {
    }

    public record Confianza(long seguro, long seguroCorrectas, long dudando, long dudandoCorrectas) {
    }

    public record PuntoDeSimulacro(Long id, Instant fecha, long totalPreguntas, long correctas,
                                   BigDecimal porcentaje) {
    }

    public record Logro(String clave, String nombre, String descripcion, long progreso, long meta,
                        Instant obtenidoEn) {
    }
}
