package com.modaexpress.auditoria.service;

import com.modaexpress.auditoria.dto.EventoRequest;
import com.modaexpress.auditoria.model.TipoEvento;

import jakarta.servlet.http.HttpServletRequest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SecurityAuditServiceTest {

    private AuditoriaService auditoriaService;
    private SecurityAuditService securityAuditService;
    private HttpServletRequest request;

    @BeforeEach
    void configurar() {

        auditoriaService = mock(AuditoriaService.class);

        request = mock(HttpServletRequest.class);

        securityAuditService = new SecurityAuditService(
            auditoriaService,
            3
        );

        when(request.getRequestURI())
            .thenReturn("/api/v1/auditoria/eventos");

        when(request.getRemoteAddr())
            .thenReturn("192.0.2.10");
    }

    @Test
    void debeRegistrarAccesoDenegado() {

        securityAuditService.registrarIncidente(
            TipoEvento.ACCESO_DENEGADO,
            "VALIDACION_PERMISOS",
            request
        );

        ArgumentCaptor<EventoRequest> captor =
            ArgumentCaptor.forClass(EventoRequest.class);

        verify(auditoriaService)
            .registrarEvento(captor.capture());

        EventoRequest evento = captor.getValue();

        assertEquals(
            TipoEvento.ACCESO_DENEGADO,
            evento.tipoEvento()
        );

        assertEquals(
            "microservicio-auditoria",
            evento.microservicio()
        );

        assertEquals(
            "VALIDACION_PERMISOS",
            evento.accion()
        );

        assertEquals(
            "RECHAZADO",
            evento.resultado()
        );

        assertEquals(
            "192.0.2.10",
            evento.direccionIp()
        );

        assertNotNull(evento.correlationId());
    }

    @Test
    void debeRegistrarTokenInvalido() {

        securityAuditService.registrarIncidente(
            TipoEvento.TOKEN_INVALIDO,
            "VALIDACION_TOKEN",
            request
        );

        ArgumentCaptor<EventoRequest> captor =
            ArgumentCaptor.forClass(EventoRequest.class);

        verify(auditoriaService)
            .registrarEvento(captor.capture());

        assertEquals(
            TipoEvento.TOKEN_INVALIDO,
            captor.getValue().tipoEvento()
        );
    }

    @Test
    void debeRespetarLimiteDeRegistros() {

        for (int i = 0; i < 10; i++) {

            securityAuditService.registrarIncidente(
                TipoEvento.ACCESO_DENEGADO,
                "VALIDACION_API_KEY",
                request
            );
        }

        verify(auditoriaService, times(3))
            .registrarEvento(any(EventoRequest.class));
    }

    @Test
    void noDebePropagarErroresDePersistencia() {

        when(auditoriaService.registrarEvento(
            any(EventoRequest.class)
        )).thenThrow(
            new RuntimeException(
                "Error simulado de persistencia"
            )
        );

        assertDoesNotThrow(() ->
            securityAuditService.registrarIncidente(
                TipoEvento.ACCESO_DENEGADO,
                "VALIDACION_PERMISOS",
                request
            )
        );
    }

    @Test
    void debeLimitarLongitudDelRecurso() {

        when(request.getRequestURI())
            .thenReturn("/" + "a".repeat(300));

        securityAuditService.registrarIncidente(
            TipoEvento.ACCESO_DENEGADO,
            "VALIDACION_PERMISOS",
            request
        );

        ArgumentCaptor<EventoRequest> captor =
            ArgumentCaptor.forClass(EventoRequest.class);

        verify(auditoriaService)
            .registrarEvento(captor.capture());

        assertEquals(
            150,
            captor.getValue().recurso().length()
        );
    }

    @Test
    void debeGenerarIdentificadoresDeCorrelacionDistintos() {

        securityAuditService.registrarIncidente(
            TipoEvento.ACCESO_DENEGADO,
            "VALIDACION_PERMISOS",
            request
        );

        securityAuditService.registrarIncidente(
            TipoEvento.TOKEN_INVALIDO,
            "VALIDACION_TOKEN",
            request
        );

        ArgumentCaptor<EventoRequest> captor =
            ArgumentCaptor.forClass(EventoRequest.class);

        verify(auditoriaService, times(2))
            .registrarEvento(captor.capture());

        assertNotEquals(
            captor.getAllValues().get(0).correlationId(),
            captor.getAllValues().get(1).correlationId()
        );
    }
}