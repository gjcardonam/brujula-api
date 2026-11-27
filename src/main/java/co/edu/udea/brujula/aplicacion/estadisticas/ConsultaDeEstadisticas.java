package co.edu.udea.brujula.aplicacion.estadisticas;

import co.edu.udea.brujula.dominio.modelo.consulta.Estadisticas;
import co.edu.udea.brujula.dominio.puerto.entrada.ConsultarEstadisticas;
import co.edu.udea.brujula.dominio.puerto.salida.EjercicioRepositorio;
import co.edu.udea.brujula.dominio.puerto.salida.IntentoRepositorio;
import co.edu.udea.brujula.dominio.puerto.salida.Reloj;
import co.edu.udea.brujula.dominio.puerto.salida.SimulacroRepositorio;
import co.edu.udea.brujula.dominio.servicio.CalculadoraDeEstadisticas;
import co.edu.udea.brujula.dominio.servicio.CierreDeSimulacros;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class ConsultaDeEstadisticas implements ConsultarEstadisticas {

    private final IntentoRepositorio intentos;
    private final SimulacroRepositorio simulacros;
    private final CierreDeSimulacros cierre;
    private final Reloj reloj;
    private final EjercicioRepositorio ejercicios;

    public ConsultaDeEstadisticas(IntentoRepositorio intentos, SimulacroRepositorio simulacros,
                                  CierreDeSimulacros cierre, Reloj reloj, EjercicioRepositorio ejercicios) {
        this.intentos = intentos;
        this.simulacros = simulacros;
        this.cierre = cierre;
        this.reloj = reloj;
        this.ejercicios = ejercicios;
    }

    @Override
    @Transactional
    public Estadisticas consultar(Long idEstudiante) {
        Instant ahora = reloj.ahora();
        cierre.cerrarLosVencidosDe(idEstudiante, ahora);
        return CalculadoraDeEstadisticas.calcular(intentos.deEstudiante(idEstudiante),
                simulacros.finalizadosDe(idEstudiante), ejercicios.conteoPorComponente(true).componentes(), ahora);
    }
}
