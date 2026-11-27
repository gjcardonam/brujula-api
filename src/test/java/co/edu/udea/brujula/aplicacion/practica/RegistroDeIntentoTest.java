package co.edu.udea.brujula.aplicacion.practica;

import co.edu.udea.brujula.apoyo.Datos;
import co.edu.udea.brujula.apoyo.dobles.EjerciciosEnMemoria;
import co.edu.udea.brujula.apoyo.dobles.IntentosEnMemoria;
import co.edu.udea.brujula.apoyo.dobles.ParametrosEnMemoria;
import co.edu.udea.brujula.apoyo.dobles.RelojFijo;
import co.edu.udea.brujula.apoyo.dobles.CatalogosEnMemoria;
import co.edu.udea.brujula.apoyo.dobles.SimulacrosEnMemoria;
import co.edu.udea.brujula.dominio.excepcion.AccesoDenegado;
import co.edu.udea.brujula.dominio.excepcion.Conflicto;
import co.edu.udea.brujula.dominio.excepcion.DatosInvalidos;
import co.edu.udea.brujula.dominio.excepcion.NoEncontrado;
import co.edu.udea.brujula.dominio.excepcion.RecursoNoDisponible;
import co.edu.udea.brujula.dominio.modelo.Ejercicio;
import co.edu.udea.brujula.dominio.modelo.Opcion;
import co.edu.udea.brujula.dominio.modelo.Simulacro;
import co.edu.udea.brujula.dominio.modelo.consulta.ResultadoDeIntento;
import co.edu.udea.brujula.dominio.puerto.entrada.RegistrarIntento;
import co.edu.udea.brujula.dominio.puerto.salida.ParametrosDelSistema;
import co.edu.udea.brujula.dominio.servicio.CierreDeSimulacros;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Registro de un intento")
class RegistroDeIntentoTest {

    private static final Long ESTUDIANTE = 7L;

    private final EjerciciosEnMemoria ejercicios = new EjerciciosEnMemoria();
    private final IntentosEnMemoria intentos = new IntentosEnMemoria();
    private final SimulacrosEnMemoria simulacros = new SimulacrosEnMemoria();
    private final RelojFijo reloj = new RelojFijo();
    private final CatalogosEnMemoria catalogos = new CatalogosEnMemoria();
    // Sin límite de reintentos para los casos que responden varias veces el mismo ejercicio.
    private final ParametrosEnMemoria parametros = new ParametrosEnMemoria()
            .con(ParametrosDelSistema.HORAS_ESPERA_TRAS_ACIERTO, 0)
            .con(ParametrosDelSistema.HORAS_ESPERA_REINTENTO, 0);
    private final CierreDeSimulacros cierre = new CierreDeSimulacros(simulacros, intentos, parametros);
    private final RegistroDeIntento registro = new RegistroDeIntento(intentos, ejercicios, catalogos, parametros,
            simulacros, cierre, reloj);

    private Ejercicio ejercicio;

    @BeforeEach
    void prepararElEjercicio() {
        ejercicio = ejercicios.agregar(Datos.ejercicioActivo(1L));
    }

    private RegistrarIntento.Respuesta respuestaCon(Opcion opcion, Integer confianza) {
        return new RegistrarIntento.Respuesta(ejercicio.id(), opcion.id(), confianza, UUID.randomUUID());
    }

    private RegistrarIntento.Respuesta respuestaCon(Opcion opcion, Integer confianza, UUID token) {
        return new RegistrarIntento.Respuesta(ejercicio.id(), opcion.id(), confianza, token);
    }

    private Simulacro simulacroEnCurso(Long idEstudiante) {
        return simulacros.guardar(Simulacro.iniciar(idEstudiante, Datos.TREINTA_MINUTOS, reloj.ahora()));
    }

    private RegistrarIntento.Respuesta enSimulacro(Simulacro simulacro, Opcion opcion, UUID token) {
        return new RegistrarIntento.Respuesta(ejercicio.id(), opcion.id(), 4, token, null, simulacro.id());
    }

    @Test
    void clasificacionSeGuardaYSeConservaAlReenviarYConsultarHistorial() {
        var peticion = respuestaCon(ejercicio.opciones().get(1), 5);
        var resultado = registro.registrar(ESTUDIANTE, peticion);
        assertEquals(co.edu.udea.brujula.dominio.modelo.TipoError.ANSIEDAD, resultado.tipoError());
        assertEquals(resultado.tipoError(), intentos.todos().getFirst().tipoError().nombre());
        var repetido = registro.registrar(ESTUDIANTE, peticion);
        assertTrue(repetido.repetido());
        assertEquals(resultado.tipoError(), repetido.tipoError());
        assertEquals(1, intentos.todos().size());
        assertEquals(resultado.tipoError(), intentos.detalle(resultado.idIntento(), ESTUDIANTE).orElseThrow().tipoError());
        assertTrue(intentos.detalle(resultado.idIntento(), 999L).isEmpty());
    }

    @Test
    void respuestaCorrectaNoSeClasificaComoErrorAunqueTengaConfianzaAlta() {
        var resultado = registro.registrar(ESTUDIANTE, respuestaCon(ejercicio.opciones().get(0), 5));
        org.junit.jupiter.api.Assertions.assertNull(resultado.tipoError());
        org.junit.jupiter.api.Assertions.assertNull(intentos.todos().getFirst().tipoError());
    }

    @Test
    void guarda_el_intento_con_su_nivel_de_confianza_y_la_hora_del_envio() {
        ResultadoDeIntento resultado = registro.registrar(ESTUDIANTE, respuestaCon(ejercicio.opciones().get(0), 5));

        assertTrue(resultado.esCorrecto());
        assertEquals(5, resultado.nivelConfianza());
        assertEquals(reloj.ahora(), resultado.respondidoEn());
        assertEquals(1, resultado.numeroIntento());
    }

    @Test
    void devuelve_la_retroalimentacion_de_la_opcion_elegida() {
        Opcion distractor = ejercicio.opciones().get(1);

        ResultadoDeIntento resultado = registro.registrar(ESTUDIANTE, respuestaCon(distractor, 2));

        assertFalse(resultado.esCorrecto());
        assertEquals(distractor.retroalimentacion(), resultado.retroalimentacion());
        assertTrue(resultado.retroalimentacionDisponible());
        assertEquals(distractor.id(), resultado.idOpcionSeleccionada());
    }

    @Test
    void avisa_cuando_la_opcion_elegida_no_tiene_retroalimentacion() {
        ResultadoDeIntento resultado = registro.registrar(ESTUDIANTE, respuestaCon(ejercicio.opciones().get(2), 1));

        assertFalse(resultado.retroalimentacionDisponible());
        assertEquals(Opcion.SIN_RETROALIMENTACION, resultado.retroalimentacion());
    }

    @Test
    void guarda_el_tiempo_de_respuesta_sin_mostrarlo_y_descarta_los_tiempos_invalidos() {
        registro.registrar(ESTUDIANTE, new RegistrarIntento.Respuesta(ejercicio.id(),
                ejercicio.opciones().get(0).id(), 3, UUID.randomUUID(), 42_000, null));
        registro.registrar(ESTUDIANTE, new RegistrarIntento.Respuesta(ejercicio.id(),
                ejercicio.opciones().get(0).id(), 3, UUID.randomUUID(), -5, null));
        registro.registrar(ESTUDIANTE, new RegistrarIntento.Respuesta(ejercicio.id(),
                ejercicio.opciones().get(0).id(), 3, UUID.randomUUID(), 4_000_000, null));

        assertEquals(42_000, intentos.todos().get(0).tiempoRespuestaMs());
        org.junit.jupiter.api.Assertions.assertNull(intentos.todos().get(1).tiempoRespuestaMs());
        org.junit.jupiter.api.Assertions.assertNull(intentos.todos().get(2).tiempoRespuestaMs());
    }

    @Test
    void en_practica_el_ejercicio_descansa_un_dia_si_falla_y_una_semana_si_acierta() {
        RelojFijo relojPropio = new RelojFijo();
        ParametrosEnMemoria porDefecto = new ParametrosEnMemoria();
        RegistroDeIntento limitado = new RegistroDeIntento(intentos, ejercicios, catalogos, porDefecto, simulacros,
                new CierreDeSimulacros(simulacros, intentos, porDefecto), relojPropio);
        limitado.registrar(ESTUDIANTE, respuestaCon(ejercicio.opciones().get(1), 2));

        Conflicto trasFallar = assertThrows(Conflicto.class,
                () -> limitado.registrar(ESTUDIANTE, respuestaCon(ejercicio.opciones().get(0), 3)));
        assertEquals("REINTENTO_EN_ESPERA", trasFallar.codigo());

        relojPropio.avanzar(Duration.ofHours(24));
        limitado.registrar(ESTUDIANTE, respuestaCon(ejercicio.opciones().get(0), 3));

        relojPropio.avanzar(Duration.ofDays(3));
        Conflicto trasAcertar = assertThrows(Conflicto.class,
                () -> limitado.registrar(ESTUDIANTE, respuestaCon(ejercicio.opciones().get(0), 3)));
        assertEquals("REINTENTO_EN_ESPERA", trasAcertar.codigo());

        relojPropio.avanzar(Duration.ofDays(4));
        limitado.registrar(ESTUDIANTE, respuestaCon(ejercicio.opciones().get(0), 3));
        assertEquals(3, intentos.todos().size());
    }

    @Test
    void los_intentos_del_simulacro_no_gastan_los_de_practica() {
        RelojFijo relojPropio = new RelojFijo();
        ParametrosEnMemoria porDefecto = new ParametrosEnMemoria();
        CierreDeSimulacros cierrePropio = new CierreDeSimulacros(simulacros, intentos, porDefecto);
        RegistroDeIntento limitado = new RegistroDeIntento(intentos, ejercicios, catalogos, porDefecto, simulacros,
                cierrePropio, relojPropio);
        Simulacro simulacro = simulacros.guardar(Simulacro.iniciar(ESTUDIANTE, Datos.TREINTA_MINUTOS,
                relojPropio.ahora()));
        limitado.registrar(ESTUDIANTE, enSimulacro(simulacro, ejercicio.opciones().get(0), UUID.randomUUID()));

        ResultadoDeIntento enPractica = limitado.registrar(ESTUDIANTE, respuestaCon(ejercicio.opciones().get(0), 3));

        assertTrue(enPractica.esCorrecto());
    }

    @Test
    void exige_el_token_de_idempotencia() {
        RegistrarIntento.Respuesta sinToken = respuestaCon(ejercicio.opciones().get(0), 3, null);

        DatosInvalidos error = assertThrows(DatosInvalidos.class, () -> registro.registrar(ESTUDIANTE, sinToken));

        assertEquals("TOKEN_IDEMPOTENCIA_REQUERIDO", error.codigo());
        assertTrue(intentos.todos().isEmpty());
    }

    @Test
    void exige_un_nivel_de_confianza_entre_uno_y_cinco() {
        assertThrows(DatosInvalidos.class,
                () -> registro.registrar(ESTUDIANTE, respuestaCon(ejercicio.opciones().get(0), null)));
        assertThrows(DatosInvalidos.class,
                () -> registro.registrar(ESTUDIANTE, respuestaCon(ejercicio.opciones().get(0), 6)));
        assertTrue(intentos.todos().isEmpty());
    }

    @Test
    void cada_respuesta_queda_como_un_intento_independiente() {
        registro.registrar(ESTUDIANTE, respuestaCon(ejercicio.opciones().get(1), 2));
        ResultadoDeIntento segundo = registro.registrar(ESTUDIANTE, respuestaCon(ejercicio.opciones().get(0), 4));

        assertEquals(2, intentos.todos().size());
        assertEquals(2, segundo.numeroIntento());
    }

    @Test
    void no_duplica_el_intento_cuando_se_reenvia_el_mismo_token() {
        UUID token = UUID.randomUUID();
        ResultadoDeIntento primero = registro.registrar(ESTUDIANTE, respuestaCon(ejercicio.opciones().get(0), 3, token));
        ResultadoDeIntento reenvio = registro.registrar(ESTUDIANTE, respuestaCon(ejercicio.opciones().get(0), 3, token));

        assertEquals(1, intentos.todos().size());
        assertEquals(primero.idIntento(), reenvio.idIntento());
        assertTrue(reenvio.repetido());
    }

    @Test
    void no_deja_ver_el_intento_de_otro_estudiante_con_su_token() {
        UUID token = UUID.randomUUID();
        registro.registrar(ESTUDIANTE, respuestaCon(ejercicio.opciones().get(0), 3, token));

        assertThrows(AccesoDenegado.class,
                () -> registro.registrar(8L, respuestaCon(ejercicio.opciones().get(0), 3, token)));
    }

    @Test
    void no_registra_sobre_un_ejercicio_desactivado() {
        ejercicios.agregar(Datos.ejercicioDesactivado(2L));
        Ejercicio desactivado = ejercicios.porId(2L).orElseThrow();

        assertThrows(RecursoNoDisponible.class, () -> registro.registrar(ESTUDIANTE,
                new RegistrarIntento.Respuesta(2L, desactivado.opciones().get(0).id(), 3, UUID.randomUUID())));
    }

    @Test
    void rechaza_una_opcion_que_no_pertenece_al_ejercicio() {
        assertThrows(DatosInvalidos.class, () -> registro.registrar(ESTUDIANTE,
                new RegistrarIntento.Respuesta(1L, 999L, 3, UUID.randomUUID())));
    }

    @Test
    void avisa_cuando_el_ejercicio_no_existe() {
        assertThrows(NoEncontrado.class, () -> registro.registrar(ESTUDIANTE,
                new RegistrarIntento.Respuesta(99L, 10L, 3, UUID.randomUUID())));
    }

    @Test
    void asocia_el_intento_al_simulacro_en_curso() {
        Simulacro simulacro = simulacroEnCurso(ESTUDIANTE);

        ResultadoDeIntento resultado = registro.registrar(ESTUDIANTE,
                enSimulacro(simulacro, ejercicio.opciones().get(1), UUID.randomUUID()));

        assertEquals(simulacro.id(), resultado.idSimulacro());
        assertEquals(simulacro.id(), intentos.todos().get(0).idSimulacro());
        assertEquals(ejercicio.opciones().get(1).retroalimentacion(), resultado.retroalimentacion());
    }

    @Test
    void no_registra_dos_veces_el_mismo_ejercicio_dentro_del_simulacro() {
        Simulacro simulacro = simulacroEnCurso(ESTUDIANTE);
        registro.registrar(ESTUDIANTE, enSimulacro(simulacro, ejercicio.opciones().get(0), UUID.randomUUID()));

        Conflicto error = assertThrows(Conflicto.class, () -> registro.registrar(ESTUDIANTE,
                enSimulacro(simulacro, ejercicio.opciones().get(1), UUID.randomUUID())));

        assertEquals("EJERCICIO_YA_RESPONDIDO", error.codigo());
        assertEquals(1, intentos.todos().size());
    }

    @Test
    void reenviar_la_misma_respuesta_tras_una_desconexion_no_la_duplica() {
        Simulacro simulacro = simulacroEnCurso(ESTUDIANTE);
        UUID token = UUID.randomUUID();
        ResultadoDeIntento primero = registro.registrar(ESTUDIANTE,
                enSimulacro(simulacro, ejercicio.opciones().get(0), token));
        reloj.avanzar(Duration.ofMinutes(45));

        ResultadoDeIntento reenvio = registro.registrar(ESTUDIANTE,
                enSimulacro(simulacro, ejercicio.opciones().get(0), token));

        assertTrue(reenvio.repetido());
        assertEquals(primero.idIntento(), reenvio.idIntento());
        assertEquals(1, intentos.todos().size());
    }

    @Test
    void no_acepta_respuestas_en_un_simulacro_finalizado() {
        Simulacro simulacro = simulacroEnCurso(ESTUDIANTE);
        cierre.cerrar(simulacro, reloj.ahora());

        Conflicto error = assertThrows(Conflicto.class, () -> registro.registrar(ESTUDIANTE,
                enSimulacro(simulacro, ejercicio.opciones().get(0), UUID.randomUUID())));

        assertEquals("SIMULACRO_FINALIZADO", error.codigo());
        assertTrue(intentos.todos().isEmpty());
    }

    @Test
    void no_acepta_respuestas_cuando_ya_se_agoto_el_tiempo() {
        Simulacro simulacro = simulacroEnCurso(ESTUDIANTE);
        reloj.avanzar(Duration.ofMinutes(30));

        Conflicto error = assertThrows(Conflicto.class, () -> registro.registrar(ESTUDIANTE,
                enSimulacro(simulacro, ejercicio.opciones().get(0), UUID.randomUUID())));

        assertEquals("SIMULACRO_FINALIZADO", error.codigo());
        assertTrue(intentos.todos().isEmpty());
    }

    @Test
    void no_deja_responder_en_el_simulacro_de_otro_estudiante() {
        Simulacro ajeno = simulacroEnCurso(8L);

        assertThrows(NoEncontrado.class, () -> registro.registrar(ESTUDIANTE,
                enSimulacro(ajeno, ejercicio.opciones().get(0), UUID.randomUUID())));
        assertTrue(intentos.todos().isEmpty());
    }
}
