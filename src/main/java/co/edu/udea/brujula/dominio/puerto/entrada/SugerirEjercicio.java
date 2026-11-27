package co.edu.udea.brujula.dominio.puerto.entrada;

import co.edu.udea.brujula.dominio.modelo.consulta.TarjetaDeEjercicio;

import java.math.BigDecimal;
import java.util.Optional;

public interface SugerirEjercicio {

    record Sugerencia(TarjetaDeEjercicio ejercicio, long intentosDelComponente, BigDecimal porcentajeDelComponente,
                      boolean primeraVez) {
    }

    Optional<Sugerencia> sugerir(Long idEstudiante);
}
