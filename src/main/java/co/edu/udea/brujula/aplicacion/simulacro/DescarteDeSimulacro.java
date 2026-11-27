package co.edu.udea.brujula.aplicacion.simulacro;

import co.edu.udea.brujula.dominio.excepcion.Conflicto;
import co.edu.udea.brujula.dominio.excepcion.NoEncontrado;
import co.edu.udea.brujula.dominio.modelo.Simulacro;
import co.edu.udea.brujula.dominio.puerto.entrada.DescartarSimulacro;
import co.edu.udea.brujula.dominio.puerto.salida.Reloj;
import co.edu.udea.brujula.dominio.puerto.salida.SimulacroRepositorio;
import co.edu.udea.brujula.dominio.servicio.CierreDeSimulacros;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DescarteDeSimulacro implements DescartarSimulacro {

    private final SimulacroRepositorio simulacros;
    private final CierreDeSimulacros cierre;
    private final Reloj reloj;

    public DescarteDeSimulacro(SimulacroRepositorio simulacros, CierreDeSimulacros cierre, Reloj reloj) {
        this.simulacros = simulacros;
        this.cierre = cierre;
        this.reloj = reloj;
    }

    @Override
    @Transactional
    public void descartar(Long idEstudiante, Long idSimulacro) {
        Simulacro simulacro = simulacros.deEstudianteParaResponder(idSimulacro, idEstudiante)
                .map(encontrado -> cierre.cerrarSiSeVencio(encontrado, reloj.ahora()))
                .orElseThrow(() -> new NoEncontrado("El simulacro no existe."));
        if (!simulacro.enCurso()) {
            throw new Conflicto("SIMULACRO_FINALIZADO",
                    "Este simulacro ya terminó y quedó guardado; no se puede descartar.");
        }
        simulacros.descartar(simulacro.id());
    }
}
