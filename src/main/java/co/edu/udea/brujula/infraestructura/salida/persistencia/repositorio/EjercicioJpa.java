package co.edu.udea.brujula.infraestructura.salida.persistencia.repositorio;

import co.edu.udea.brujula.infraestructura.salida.persistencia.entidad.EjercicioEntidad;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EjercicioJpa extends JpaRepository<EjercicioEntidad, Long> {

    @EntityGraph(attributePaths = {"componente", "competencia", "nivel"})
    @Query("select e from EjercicioEntidad e where (:soloActivos = false or e.estado = 'Activo') "
            + "and (:idComponente is null or e.componente.id = :idComponente) "
            + "and (:idCompetencia is null or e.competencia.id = :idCompetencia) order by e.numero asc")
    Page<EjercicioEntidad> listar(@Param("soloActivos") boolean soloActivos,
                                  @Param("idComponente") Long idComponente,
                                  @Param("idCompetencia") Long idCompetencia, Pageable pageable);

    @EntityGraph(attributePaths = {"componente", "competencia", "nivel"})
    @Query("select e from EjercicioEntidad e where e.estado = 'Activo' order by e.numero asc")
    List<EjercicioEntidad> activos();

    @EntityGraph(attributePaths = {"componente", "competencia", "nivel", "opciones", "creador"})
    @Query("select e from EjercicioEntidad e where e.id = :id")
    Optional<EjercicioEntidad> buscarCompleto(@Param("id") Long id);

    @Query("select e.componente.id, e.componente.nombre, count(e) from EjercicioEntidad e "
            + "where (:soloActivos = false or e.estado = 'Activo') "
            + "group by e.componente.id, e.componente.nombre order by e.componente.id")
    List<Object[]> contarPorComponente(@Param("soloActivos") boolean soloActivos);

    @Query("select count(e) from EjercicioEntidad e where (:soloActivos = false or e.estado = 'Activo')")
    long contarTotal(@Param("soloActivos") boolean soloActivos);

    @Query("select e.id from EjercicioEntidad e where lower(trim(e.enunciado)) = lower(trim(:enunciado))")
    List<Long> idsConEnunciado(@Param("enunciado") String enunciado);

    @Query(value = """
            select e.id_ejercicio from ejercicios e
            where e.estado = 'Activo' and e.id_ejercicio <> :idActual
              and (cast(:idComponente as bigint) is null or e.id_componente = cast(:idComponente as bigint))
              and (cast(:idCompetencia as bigint) is null or e.id_competencia = cast(:idCompetencia as bigint))
              and not exists (select 1 from (select i.es_correcto, i.respondido_en from intentos i
                                             where i.id_ejercicio = e.id_ejercicio and i.id_usuario = :idUsuario
                                               and i.id_simulacro is null
                                             order by i.respondido_en desc, i.id_intento desc
                                             limit 1) ultimo
                              where ultimo.respondido_en > now() - make_interval(hours =>
                                  case when ultimo.es_correcto then :horasTrasAcierto else :horasTrasFallo end))
            order by (exists (select 1 from intentos i
                              where i.id_ejercicio = e.id_ejercicio and i.id_usuario = :idUsuario)) asc,
                     random()
            limit 1
            """, nativeQuery = true)
    Optional<Long> siguienteParaPractica(@Param("idActual") Long idActual,
                                         @Param("idComponente") Long idComponente,
                                         @Param("idCompetencia") Long idCompetencia,
                                         @Param("idUsuario") Long idUsuario,
                                         @Param("horasTrasFallo") int horasTrasFallo,
                                         @Param("horasTrasAcierto") int horasTrasAcierto);

    @Query(value = """
            select e.id_ejercicio from ejercicios e
            where e.estado = 'Activo'
              and not exists (select 1 from intentos i
                              where i.id_simulacro = :idSimulacro and i.id_ejercicio = e.id_ejercicio)
            order by md5(cast(:idSimulacro as text) || '-' || cast(e.id_ejercicio as text))
            limit 1
            """, nativeQuery = true)
    Optional<Long> siguienteParaSimulacro(@Param("idSimulacro") Long idSimulacro);
}
