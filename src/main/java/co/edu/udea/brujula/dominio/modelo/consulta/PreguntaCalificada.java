package co.edu.udea.brujula.dominio.modelo.consulta;

public record PreguntaCalificada(Long idComponente, String componente, Long idCompetencia, String competencia,
                                 boolean respondida, boolean correcta) {
}
