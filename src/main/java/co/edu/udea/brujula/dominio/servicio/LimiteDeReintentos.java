package co.edu.udea.brujula.dominio.servicio;

import co.edu.udea.brujula.dominio.puerto.salida.ParametrosDelSistema;

import java.time.Duration;
import java.time.Instant;

public final class LimiteDeReintentos {

    private static final int HORAS_TRAS_FALLO = 24;
    private static final int HORAS_TRAS_ACIERTO = 168;

    private LimiteDeReintentos() {
    }

    public record Practica(long intentos, Instant ultimo, boolean ultimoCorrecto) {

        public static Practica sinIntentos() {
            return new Practica(0, null, false);
        }
    }

    public record Descanso(int horasTrasFallo, int horasTrasAcierto) {

        public static Descanso segun(ParametrosDelSistema parametros) {
            return new Descanso(
                    parametros.entero(ParametrosDelSistema.HORAS_ESPERA_REINTENTO, HORAS_TRAS_FALLO),
                    parametros.entero(ParametrosDelSistema.HORAS_ESPERA_TRAS_ACIERTO, HORAS_TRAS_ACIERTO));
        }
    }

    public static String enPalabras(int horas) {
        if (horas % 24 == 0) {
            int dias = horas / 24;
            return dias == 1 ? "un día" : dias + " días";
        }
        return horas == 1 ? "una hora" : horas + " horas";
    }

    public static Instant disponibleDesde(Practica practica, Descanso descanso) {
        if (practica.ultimo() == null) return null;
        int horas = practica.ultimoCorrecto() ? descanso.horasTrasAcierto() : descanso.horasTrasFallo();
        return horas <= 0 ? null : practica.ultimo().plus(Duration.ofHours(horas));
    }

    public static Instant enDescansoHasta(Practica practica, Descanso descanso, Instant ahora) {
        Instant desde = disponibleDesde(practica, descanso);
        return desde != null && ahora.isBefore(desde) ? desde : null;
    }
}
