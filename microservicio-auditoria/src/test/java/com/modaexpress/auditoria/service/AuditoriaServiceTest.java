package com.modaexpress.auditoria.service;

import com.modaexpress.auditoria.dto.EventoRequest;
import com.modaexpress.auditoria.dto.EventoResponse;
import com.modaexpress.auditoria.model.*;
import com.modaexpress.auditoria.repository.EventoAuditoriaRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuditoriaServiceTest {

    private EventoAuditoriaRepository eventoRepository;
    private DeteccionAmenazasService deteccionService;
    private AuditoriaService auditoriaService;

    @BeforeEach
    void configurar() {

        eventoRepository =
            mock(EventoAuditoriaRepository.class);

        deteccionService =
            mock(DeteccionAmenazasService.class);

        auditoriaService = new AuditoriaService(
            eventoRepository,
            deteccionService
        );
    }

    private EventoRequest crearRequest(
            String correlationId) {

        return new EventoRequest(
            1L,
            TipoEvento.LOGIN_EXITOSO,
            "backend-fullstack",
            "INICIAR_SESION",
            "USUARIO-1",
            "EXITOSO",
            "192.0.2.20",
            correlationId
        );
    }

    private EventoAuditoria crearEvento() {

        EventoAuditoria evento =
            new EventoAuditoria();

        evento.setUsuarioId(1L);
        evento.setTipoEvento(TipoEvento.LOGIN_EXITOSO);
        evento.setMicroservicio("backend-fullstack");
        evento.setAccion("INICIAR_SESION");
        evento.setRecurso("USUARIO-1");
        evento.setResultado("EXITOSO");
        evento.setDireccionIp("192.0.2.20");
        evento.setCorrelationId("TEST-001");
        evento.setSeveridad(NivelSeveridad.INFORMATIVA);

        return evento;
    }

    private void configurarRegistro() {

        when(deteccionService.clasificarSeveridad(
            TipoEvento.LOGIN_EXITOSO
        )).thenReturn(
            NivelSeveridad.INFORMATIVA
        );

        when(eventoRepository.save(
            any(EventoAuditoria.class)
        )).thenAnswer(
            invocation -> invocation.getArgument(0)
        );
    }

    @Test
    void debeRegistrarEventoCorrectamente() {

        configurarRegistro();

        EventoResponse respuesta =
            auditoriaService.registrarEvento(
                crearRequest("TEST-001")
            );

        ArgumentCaptor<EventoAuditoria> captor =
            ArgumentCaptor.forClass(EventoAuditoria.class);

        verify(eventoRepository)
            .save(captor.capture());

        EventoAuditoria evento = captor.getValue();

        assertNotNull(respuesta);

        assertEquals(1L, evento.getUsuarioId());

        assertEquals(
            TipoEvento.LOGIN_EXITOSO,
            evento.getTipoEvento()
        );

        assertEquals(
            "backend-fullstack",
            evento.getMicroservicio()
        );

        assertEquals(
            "INICIAR_SESION",
            evento.getAccion()
        );

        assertEquals(
            "USUARIO-1",
            evento.getRecurso()
        );

        assertEquals(
            "EXITOSO",
            evento.getResultado()
        );

        assertEquals(
            "192.0.2.20",
            evento.getDireccionIp()
        );

        assertEquals(
            NivelSeveridad.INFORMATIVA,
            evento.getSeveridad()
        );
    }

    @Test
    void debeGenerarCorrelationIdAutomaticamente() {

        configurarRegistro();

        auditoriaService.registrarEvento(
            crearRequest(null)
        );

        ArgumentCaptor<EventoAuditoria> captor =
            ArgumentCaptor.forClass(EventoAuditoria.class);

        verify(eventoRepository)
            .save(captor.capture());

        String correlationId =
            captor.getValue().getCorrelationId();

        assertNotNull(correlationId);

        assertDoesNotThrow(() -> {
            UUID.fromString(correlationId);
        });
    }

    @Test
    void debeConservarCorrelationIdRecibido() {

        configurarRegistro();

        auditoriaService.registrarEvento(
            crearRequest("CORRELACION-123")
        );

        ArgumentCaptor<EventoAuditoria> captor =
            ArgumentCaptor.forClass(EventoAuditoria.class);

        verify(eventoRepository)
            .save(captor.capture());

        assertEquals(
            "CORRELACION-123",
            captor.getValue().getCorrelationId()
        );
    }

    @Test
    void debeClasificarGuardarYAnalizarEnOrden() {

        configurarRegistro();

        auditoriaService.registrarEvento(
            crearRequest("TEST-002")
        );

        InOrder orden = inOrder(
            deteccionService,
            eventoRepository
        );

        orden.verify(deteccionService)
            .clasificarSeveridad(
                TipoEvento.LOGIN_EXITOSO
            );

        orden.verify(eventoRepository)
            .save(any(EventoAuditoria.class));

        orden.verify(deteccionService)
            .analizarEvento(
                any(EventoAuditoria.class)
            );
    }

    @Test
    void debeBuscarEventoPorId() {

        when(eventoRepository.findById(1L))
            .thenReturn(
                Optional.of(crearEvento())
            );

        EventoResponse respuesta =
            auditoriaService.buscarPorId(1L);

        assertNotNull(respuesta);

        assertEquals(
            TipoEvento.LOGIN_EXITOSO,
            respuesta.tipoEvento()
        );

        verify(eventoRepository)
            .findById(1L);
    }

    @Test
    void debeLanzar404SiEventoNoExiste() {

        when(eventoRepository.findById(999L))
            .thenReturn(Optional.empty());

        ResponseStatusException excepcion =
            assertThrows(
                ResponseStatusException.class,
                () -> auditoriaService.buscarPorId(999L)
            );

        assertEquals(
            HttpStatus.NOT_FOUND,
            excepcion.getStatusCode()
        );

        assertEquals(
            "Evento de auditoria no encontrado",
            excepcion.getReason()
        );
    }

    @Test
    void debeListarEventosPaginados() {

        Pageable pageable = PageRequest.of(0, 10);

        Page<EventoAuditoria> pagina =
            new PageImpl<>(
                List.of(crearEvento()),
                pageable,
                1
            );

        when(eventoRepository.findAll(pageable))
            .thenReturn(pagina);

        Page<EventoResponse> resultado =
            auditoriaService.listarEventos(pageable);

        assertEquals(1, resultado.getTotalElements());

        assertEquals(
            TipoEvento.LOGIN_EXITOSO,
            resultado.getContent().get(0).tipoEvento()
        );

        verify(eventoRepository)
            .findAll(pageable);
    }

    @Test
    void debeFiltrarPorTipoEvento() {

        Pageable pageable = PageRequest.of(0, 10);

        Page<EventoAuditoria> pagina =
            new PageImpl<>(
                List.of(crearEvento()),
                pageable,
                1
            );

        when(eventoRepository.findByTipoEvento(
            TipoEvento.LOGIN_EXITOSO,
            pageable
        )).thenReturn(pagina);

        Page<EventoResponse> resultado =
            auditoriaService.buscarPorTipo(
                TipoEvento.LOGIN_EXITOSO,
                pageable
            );

        assertEquals(1, resultado.getTotalElements());

        assertEquals(
            TipoEvento.LOGIN_EXITOSO,
            resultado.getContent().get(0).tipoEvento()
        );

        verify(eventoRepository)
            .findByTipoEvento(
                TipoEvento.LOGIN_EXITOSO,
                pageable
            );
    }

    @Test
    void debeFiltrarPorSeveridad() {

        Pageable pageable = PageRequest.of(0, 10);

        Page<EventoAuditoria> pagina =
            new PageImpl<>(
                List.of(crearEvento()),
                pageable,
                1
            );

        when(eventoRepository.findBySeveridad(
            NivelSeveridad.INFORMATIVA,
            pageable
        )).thenReturn(pagina);

        Page<EventoResponse> resultado =
            auditoriaService.buscarPorSeveridad(
                NivelSeveridad.INFORMATIVA,
                pageable
            );

        assertEquals(1, resultado.getTotalElements());

        assertEquals(
            NivelSeveridad.INFORMATIVA,
            resultado.getContent().get(0).severidad()
        );

        verify(eventoRepository)
            .findBySeveridad(
                NivelSeveridad.INFORMATIVA,
                pageable
            );
    }

    @Test
    void debeFiltrarPorMicroservicioYCorrelationId() {

        Pageable pageable = PageRequest.of(0, 10);

        Page<EventoAuditoria> pagina =
            new PageImpl<>(
                List.of(crearEvento()),
                pageable,
                1
            );

        when(eventoRepository.findByMicroservicio(
            "backend-fullstack",
            pageable
        )).thenReturn(pagina);

        when(eventoRepository.findByCorrelationId(
            "TEST-001",
            pageable
        )).thenReturn(pagina);

        Page<EventoResponse> porMicroservicio =
            auditoriaService.buscarPorMicroservicio(
                "backend-fullstack",
                pageable
            );

        Page<EventoResponse> porCorrelationId =
            auditoriaService.buscarPorCorrelationId(
                "TEST-001",
                pageable
            );

        assertEquals(
            1,
            porMicroservicio.getTotalElements()
        );

        assertEquals(
            1,
            porCorrelationId.getTotalElements()
        );

        assertEquals(
            "backend-fullstack",
            porMicroservicio.getContent()
                .get(0).microservicio()
        );

        assertEquals(
            "TEST-001",
            porCorrelationId.getContent()
                .get(0).correlationId()
        );

        verify(eventoRepository)
            .findByMicroservicio(
                "backend-fullstack",
                pageable
            );

        verify(eventoRepository)
            .findByCorrelationId(
                "TEST-001",
                pageable
            );
    }
}