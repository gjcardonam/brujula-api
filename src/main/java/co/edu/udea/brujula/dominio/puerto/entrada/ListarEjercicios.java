package co.edu.udea.brujula.dominio.puerto.entrada;

import co.edu.udea.brujula.dominio.modelo.Pagina;
import co.edu.udea.brujula.dominio.modelo.consulta.TarjetaDeEjercicio;

public interface ListarEjercicios {

    record Filtro(Long idComponente, Long idCompetencia, int pagina) {
    }

    Pagina<TarjetaDeEjercicio> listar(Long idUsuario, boolean esAdministrador, Filtro filtro);
}
