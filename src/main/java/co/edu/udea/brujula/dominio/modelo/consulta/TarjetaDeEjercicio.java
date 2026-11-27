package co.edu.udea.brujula.dominio.modelo.consulta;

import co.edu.udea.brujula.dominio.modelo.Ejercicio;

import java.time.Instant;

public record TarjetaDeEjercicio(Long id, Integer numero, Long idComponente, String componente, Long idCompetencia,
                                 String competencia, String nivel, String estado, long intentos,
                                 Boolean ultimoCorrecto, Instant disponibleDesde) {

    public static TarjetaDeEjercicio de(Ejercicio ejercicio) {
        return conPractica(ejercicio, 0, null, null);
    }

    public static TarjetaDeEjercicio conPractica(Ejercicio ejercicio, long intentos, Boolean ultimoCorrecto,
                                                 Instant disponibleDesde) {
        return new TarjetaDeEjercicio(ejercicio.id(), ejercicio.numero(), ejercicio.componente().id(),
                ejercicio.componente().nombre(), ejercicio.competencia().id(), ejercicio.competencia().nombre(),
                ejercicio.nivel().nombre(), ejercicio.estado(), intentos, ultimoCorrecto, disponibleDesde);
    }
}
