package co.edu.udea.brujula.dominio.puerto.salida;

import co.edu.udea.brujula.dominio.modelo.Ejercicio;
import co.edu.udea.brujula.dominio.modelo.Pagina;
import co.edu.udea.brujula.dominio.modelo.consulta.ComponentesDelBanco;
import co.edu.udea.brujula.dominio.servicio.LimiteDeReintentos;

import java.util.List;
import java.util.Optional;

public interface EjercicioRepositorio {

    Pagina<Ejercicio> buscar(Long idComponente, Long idCompetencia, boolean soloActivos, int pagina, int tamano);

    Optional<Ejercicio> porId(Long id);

    ComponentesDelBanco conteoPorComponente(boolean soloActivos);

    boolean existeOtroConEnunciado(String enunciado, Long idExcluido);

    Ejercicio guardar(Ejercicio ejercicio);

    Optional<Long> siguienteParaPractica(Long idActual, Long idComponente, Long idCompetencia, Long idEstudiante,
                                         LimiteDeReintentos.Descanso descanso);

    List<Ejercicio> activos();

    long cantidadDeActivos();

    Optional<Long> siguienteParaSimulacro(Long idSimulacro);
}
