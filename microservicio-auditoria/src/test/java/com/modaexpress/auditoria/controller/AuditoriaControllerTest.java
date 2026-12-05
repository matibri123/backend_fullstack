package com.modaexpress.auditoria.controller;

import com.modaexpress.auditoria.dto.*;
import com.modaexpress.auditoria.model.*;
import com.modaexpress.auditoria.service.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuditoriaControllerTest {

    private AuditoriaService auditoriaService;
    private AlertaService alertaService;
    private EstadisticasService estadisticasService;
    private AuditoriaController controller;
    private Authentication authentication;

    @BeforeEach
    void configurar() {

        auditoriaService = mock(AuditoriaService.class);

        alertaService = mock(AlertaService.class);

        estadisticasService = mock(EstadisticasService.class);

        authentication = mock(Authentication.class);

        controller = new AuditoriaController(
            auditoriaService,
            alertaService,
            estadisticasService
        );
    }

    private EventoRequest crearEventoRequest() {

        return new EventoRequest(
            1L,
            TipoEvento.LOGIN_EXITOSO,
            "backend-fullstack",
            "INICIAR_SESION",
            "USUARIO-1",
            "EXITOSO",
            "192.0.2.10",
            "TEST-CONTROLLER-001"
        );
    }

    @Test
    void debeRegistrarEventoCorrectamente() {

        EventoRequest request = crearEventoRequest();

        EventoResponse eventoResponse =
            mock(EventoResponse.class);

        when(authentication.isAuthenticated())
            .thenReturn(true);

        when(authentication.getName())
            .thenReturn("backend-fullstack");

        when(auditoriaService.registrarEvento(request))
            .thenReturn(eventoResponse);

        ResponseEntity<EventoResponse> respuesta =
            controller.registrarEvento(
                request,
                authentication
            );

        assertEquals(
            HttpStatus.CREATED,
            respuesta.getStatusCode()
        );

        assertSame(
            eventoResponse,
            respuesta.getBody()
        );

        verify(auditoriaService)
            .registrarEvento(request);
    }

    @Test
    void debeRechazarServicioNoAutenticado() {

        when(authentication.isAuthenticated())
            .thenReturn(false);

        ResponseStatusException excepcion =
            assertThrows(
                ResponseStatusException.class,
                () -> controller.registrarEvento(
                    crearEventoRequest(),
                    authentication
                )
            );

        assertEquals(
            HttpStatus.UNAUTHORIZED,
            excepcion.getStatusCode()
        );

        verifyNoInteractions(auditoriaService);
    }

    @Test
    void debeRechazarAutenticacionNula() {

        ResponseStatusException excepcion =
            assertThrows(
                ResponseStatusException.class,
                () -> controller.registrarEvento(
                    crearEventoRequest(),
                    null
                )
            );

        assertEquals(
            HttpStatus.UNAUTHORIZED,
            excepcion.getStatusCode()
        );

        verifyNoInteractions(auditoriaService);
    }

    @Test
    void debeImpedirSuplantacionDeMicroservicio() {

        when(authentication.isAuthenticated())
            .thenReturn(true);

        when(authentication.getName())
            .thenReturn("microservicio-pagos");

        ResponseStatusException excepcion =
            assertThrows(
                ResponseStatusException.class,
                () -> controller.registrarEvento(
                    crearEventoRequest(),
                    authentication
                )
            );

        assertEquals(
            HttpStatus.FORBIDDEN,
            excepcion.getStatusCode()
        );

        verifyNoInteractions(auditoriaService);
    }

    @Test
    void debeListarEventosCorrectamente() {

        when(auditoriaService.listarEventos(
            any(Pageable.class)
        )).thenReturn(Page.empty());

        ResponseEntity<Page<EventoResponse>> respuesta =
            controller.listarEventos(
                null,
                null,
                null,
                null,
                0,
                20
            );

        assertEquals(
            HttpStatus.OK,
            respuesta.getStatusCode()
        );

        ArgumentCaptor<Pageable> captor =
            ArgumentCaptor.forClass(Pageable.class);

        verify(auditoriaService)
            .listarEventos(captor.capture());

        Pageable paginacion = captor.getValue();

        assertEquals(
            0,
            paginacion.getPageNumber()
        );

        assertEquals(
            20,
            paginacion.getPageSize()
        );

        assertEquals(
            Sort.Direction.DESC,
            paginacion.getSort()
                .getOrderFor("fecha")
                .getDirection()
        );

        assertEquals(
            Sort.Direction.DESC,
            paginacion.getSort()
                .getOrderFor("id")
                .getDirection()
        );
    }

    @Test
    void debeFiltrarEventosPorTipo() {

        when(auditoriaService.buscarPorTipo(
            eq(TipoEvento.LOGIN_FALLIDO),
            any(Pageable.class)
        )).thenReturn(Page.empty());

        ResponseEntity<Page<EventoResponse>> respuesta =
            controller.listarEventos(
                TipoEvento.LOGIN_FALLIDO,
                null,
                null,
                null,
                0,
                20
            );

        assertEquals(
            HttpStatus.OK,
            respuesta.getStatusCode()
        );

        verify(auditoriaService)
            .buscarPorTipo(
                eq(TipoEvento.LOGIN_FALLIDO),
                any(Pageable.class)
            );
    }

    @Test
    void debeFiltrarEventosPorSeveridad() {

        when(auditoriaService.buscarPorSeveridad(
            eq(NivelSeveridad.ALTA),
            any(Pageable.class)
        )).thenReturn(Page.empty());

        ResponseEntity<Page<EventoResponse>> respuesta =
            controller.listarEventos(
                null,
                NivelSeveridad.ALTA,
                null,
                null,
                0,
                20
            );

        assertEquals(
            HttpStatus.OK,
            respuesta.getStatusCode()
        );

        verify(auditoriaService)
            .buscarPorSeveridad(
                eq(NivelSeveridad.ALTA),
                any(Pageable.class)
            );
    }

    @Test
    void debeFiltrarEventosPorMicroservicio() {

        when(auditoriaService.buscarPorMicroservicio(
            eq("backend-fullstack"),
            any(Pageable.class)
        )).thenReturn(Page.empty());

        ResponseEntity<Page<EventoResponse>> respuesta =
            controller.listarEventos(
                null,
                null,
                "backend-fullstack",
                null,
                0,
                20
            );

        assertEquals(
            HttpStatus.OK,
            respuesta.getStatusCode()
        );

        verify(auditoriaService)
            .buscarPorMicroservicio(
                eq("backend-fullstack"),
                any(Pageable.class)
            );
    }

    @Test
    void debeFiltrarEventosPorCorrelationId() {

        when(auditoriaService.buscarPorCorrelationId(
            eq("TEST-CONTROLLER-001"),
            any(Pageable.class)
        )).thenReturn(Page.empty());

        ResponseEntity<Page<EventoResponse>> respuesta =
            controller.listarEventos(
                null,
                null,
                null,
                "TEST-CONTROLLER-001",
                0,
                20
            );

        assertEquals(
            HttpStatus.OK,
            respuesta.getStatusCode()
        );

        verify(auditoriaService)
            .buscarPorCorrelationId(
                eq("TEST-CONTROLLER-001"),
                any(Pageable.class)
            );
    }

    @Test
    void debeRechazarMultiplesFiltros() {

        ResponseStatusException excepcion =
            assertThrows(
                ResponseStatusException.class,
                () -> controller.listarEventos(
                    TipoEvento.LOGIN_FALLIDO,
                    NivelSeveridad.BAJA,
                    null,
                    null,
                    0,
                    20
                )
            );

        assertEquals(
            HttpStatus.BAD_REQUEST,
            excepcion.getStatusCode()
        );

        assertEquals(
            "Utilice un filtro a la vez",
            excepcion.getReason()
        );

        verifyNoInteractions(auditoriaService);
    }

    @Test
    void debeRechazarPaginacionInvalida() {

        ResponseStatusException paginaNegativa =
            assertThrows(
                ResponseStatusException.class,
                () -> controller.listarEventos(
                    null,
                    null,
                    null,
                    null,
                    -1,
                    20
                )
            );

        ResponseStatusException tamanoExcesivo =
            assertThrows(
                ResponseStatusException.class,
                () -> controller.listarEventos(
                    null,
                    null,
                    null,
                    null,
                    0,
                    101
                )
            );

        ResponseStatusException tamanoCero =
            assertThrows(
                ResponseStatusException.class,
                () -> controller.listarEventos(
                    null,
                    null,
                    null,
                    null,
                    0,
                    0
                )
            );

        assertEquals(
            HttpStatus.BAD_REQUEST,
            paginaNegativa.getStatusCode()
        );

        assertEquals(
            HttpStatus.BAD_REQUEST,
            tamanoExcesivo.getStatusCode()
        );

        assertEquals(
            HttpStatus.BAD_REQUEST,
            tamanoCero.getStatusCode()
        );

        verifyNoInteractions(auditoriaService);
    }

    @Test
    void debeBuscarEventoPorId() {

        EventoResponse eventoResponse =
            mock(EventoResponse.class);

        when(auditoriaService.buscarPorId(1L))
            .thenReturn(eventoResponse);

        ResponseEntity<EventoResponse> respuesta =
            controller.buscarEvento(1L);

        assertEquals(
            HttpStatus.OK,
            respuesta.getStatusCode()
        );

        assertSame(
            eventoResponse,
            respuesta.getBody()
        );

        verify(auditoriaService)
            .buscarPorId(1L);
    }

    @Test
    void debeListarYFiltrarAlertas() {

        when(alertaService.listarAlertas(
            any(Pageable.class)
        )).thenReturn(Page.empty());

        when(alertaService.buscarPorEstado(
            eq(EstadoAlerta.PENDIENTE),
            any(Pageable.class)
        )).thenReturn(Page.empty());

        when(alertaService.buscarPorSeveridad(
            eq(NivelSeveridad.ALTA),
            any(Pageable.class)
        )).thenReturn(Page.empty());

        assertEquals(
            HttpStatus.OK,
            controller.listarAlertas(
                null,
                null,
                0,
                20
            ).getStatusCode()
        );

        assertEquals(
            HttpStatus.OK,
            controller.listarAlertas(
                EstadoAlerta.PENDIENTE,
                null,
                0,
                20
            ).getStatusCode()
        );

        assertEquals(
            HttpStatus.OK,
            controller.listarAlertas(
                null,
                NivelSeveridad.ALTA,
                0,
                20
            ).getStatusCode()
        );

        verify(alertaService)
            .listarAlertas(any(Pageable.class));

        verify(alertaService)
            .buscarPorEstado(
                eq(EstadoAlerta.PENDIENTE),
                any(Pageable.class)
            );

        verify(alertaService)
            .buscarPorSeveridad(
                eq(NivelSeveridad.ALTA),
                any(Pageable.class)
            );

        ResponseStatusException excepcion =
            assertThrows(
                ResponseStatusException.class,
                () -> controller.listarAlertas(
                    EstadoAlerta.PENDIENTE,
                    NivelSeveridad.ALTA,
                    0,
                    20
                )
            );

        assertEquals(
            HttpStatus.BAD_REQUEST,
            excepcion.getStatusCode()
        );
    }

    @Test
    void debeObtenerEstadisticas() {

        EstadisticasResponse estadisticas =
            mock(EstadisticasResponse.class);

        when(estadisticasService.obtenerEstadisticas())
            .thenReturn(estadisticas);

        ResponseEntity<EstadisticasResponse> respuesta =
            controller.obtenerEstadisticas();

        assertEquals(
            HttpStatus.OK,
            respuesta.getStatusCode()
        );

        assertSame(
            estadisticas,
            respuesta.getBody()
        );

        verify(estadisticasService)
            .obtenerEstadisticas();
    }

    @Test
    void debeRevisarAlertaCorrectamente() {

        RevisarAlertaRequest request =
            new RevisarAlertaRequest(
                EstadoAlerta.EN_REVISION,
                "Investigando incidente"
            );

        AlertaResponse alertaResponse =
            mock(AlertaResponse.class);

        when(authentication.getName())
            .thenReturn("admin@modaexpress.cl");

        when(alertaService.revisarAlerta(
            1L,
            request,
            "admin@modaexpress.cl"
        )).thenReturn(alertaResponse);

        ResponseEntity<AlertaResponse> respuesta =
            controller.revisarAlerta(
                1L,
                request,
                authentication
            );

        assertEquals(
            HttpStatus.OK,
            respuesta.getStatusCode()
        );

        assertSame(
            alertaResponse,
            respuesta.getBody()
        );

        verify(alertaService)
            .revisarAlerta(
                1L,
                request,
                "admin@modaexpress.cl"
            );
    }
}