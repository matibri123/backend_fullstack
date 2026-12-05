package com.modaexpress.auditoria.service;

import com.modaexpress.auditoria.model.*;
import com.modaexpress.auditoria.repository.EventoAuditoriaRepository;
import com.modaexpress.auditoria.repository.AlertaSeguridadRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.mockito.ArgumentCaptor;

import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DeteccionAmenazasServiceTest {

    private EventoAuditoriaRepository eventoRepository;
    private AlertaSeguridadRepository alertaRepository;
    private DeteccionAmenazasService deteccionService;

    @BeforeEach
    void configurar() {

        eventoRepository =
            mock(EventoAuditoriaRepository.class);

        alertaRepository =
            mock(AlertaSeguridadRepository.class);

        deteccionService = new DeteccionAmenazasService(
            eventoRepository,
            alertaRepository
        );

        ReflectionTestUtils.setField(
            deteccionService,
            "intentosMaximos",
            5
        );

        ReflectionTestUtils.setField(
            deteccionService,
            "ventanaMinutos",
            10
        );
    }

    private EventoAuditoria crearEvento(
            TipoEvento tipo,
            NivelSeveridad severidad,
            String ip,
            Long usuarioId) {

        EventoAuditoria evento =
            new EventoAuditoria();

        evento.setTipoEvento(tipo);
        evento.setSeveridad(severidad);
        evento.setDireccionIp(ip);
        evento.setUsuarioId(usuarioId);
        evento.setMicroservicio("backend-fullstack");
        evento.setAccion("PRUEBA_SEGURIDAD");
        evento.setResultado("PRUEBA");
        evento.setCorrelationId("TEST-SEGURIDAD");

        return evento;
    }

    @Test
    void debeClasificarSeveridadInformativa() {

        assertEquals(
            NivelSeveridad.INFORMATIVA,
            deteccionService.clasificarSeveridad(
                TipoEvento.LOGIN_EXITOSO
            )
        );

        assertEquals(
            NivelSeveridad.INFORMATIVA,
            deteccionService.clasificarSeveridad(
                TipoEvento.PRODUCTO_CREADO
            )
        );

        assertEquals(
            NivelSeveridad.INFORMATIVA,
            deteccionService.clasificarSeveridad(
                TipoEvento.PAGO_APROBADO
            )
        );
    }

    @Test
    void debeClasificarSeveridadBaja() {

        assertEquals(
            NivelSeveridad.BAJA,
            deteccionService.clasificarSeveridad(
                TipoEvento.LOGIN_FALLIDO
            )
        );

        assertEquals(
            NivelSeveridad.BAJA,
            deteccionService.clasificarSeveridad(
                TipoEvento.PAGO_RECHAZADO
            )
        );

        assertEquals(
            NivelSeveridad.BAJA,
            deteccionService.clasificarSeveridad(
                TipoEvento.STOCK_INSUFICIENTE
            )
        );
    }

    @Test
    void debeClasificarSeveridadMedia() {

        assertEquals(
            NivelSeveridad.MEDIA,
            deteccionService.clasificarSeveridad(
                TipoEvento.ACCESO_DENEGADO
            )
        );

        assertEquals(
            NivelSeveridad.MEDIA,
            deteccionService.clasificarSeveridad(
                TipoEvento.TOKEN_INVALIDO
            )
        );

        assertEquals(
            NivelSeveridad.MEDIA,
            deteccionService.clasificarSeveridad(
                TipoEvento.CAMBIO_PRECIO
            )
        );

        assertEquals(
            NivelSeveridad.MEDIA,
            deteccionService.clasificarSeveridad(
                TipoEvento.AJUSTE_INVENTARIO
            )
        );

        assertEquals(
            NivelSeveridad.MEDIA,
            deteccionService.clasificarSeveridad(
                TipoEvento.LIMITE_SOLICITUDES_EXCEDIDO
            )
        );
    }

    @Test
    void debeClasificarSeveridadAlta() {

        assertEquals(
            NivelSeveridad.ALTA,
            deteccionService.clasificarSeveridad(
                TipoEvento.POSIBLE_FUERZA_BRUTA
            )
        );

        assertEquals(
            NivelSeveridad.ALTA,
            deteccionService.clasificarSeveridad(
                TipoEvento.CAMBIO_ROL
            )
        );

        assertEquals(
            NivelSeveridad.ALTA,
            deteccionService.clasificarSeveridad(
                TipoEvento.USUARIO_ELIMINADO
            )
        );

        assertEquals(
            NivelSeveridad.ALTA,
            deteccionService.clasificarSeveridad(
                TipoEvento.REEMBOLSO
            )
        );
    }

    @Test
    void debeClasificarSeveridadCritica() {

        assertEquals(
            NivelSeveridad.CRITICA,
            deteccionService.clasificarSeveridad(
                TipoEvento.ACTIVIDAD_SOSPECHOSA
            )
        );
    }

    @Test
    void noDebeGenerarAlertaParaEventoInformativo() {

        EventoAuditoria evento = crearEvento(
            TipoEvento.LOGIN_EXITOSO,
            NivelSeveridad.INFORMATIVA,
            "192.0.2.30",
            1L
        );

        deteccionService.analizarEvento(evento);

        verifyNoInteractions(alertaRepository);
        verifyNoInteractions(eventoRepository);
    }

    @Test
    void noDebeGenerarAlertaAntesDelLimite() {

        EventoAuditoria evento = crearEvento(
            TipoEvento.LOGIN_FALLIDO,
            NivelSeveridad.BAJA,
            "192.0.2.30",
            1L
        );

        when(eventoRepository
            .countByTipoEventoAndDireccionIpAndFechaAfter(
                eq(TipoEvento.LOGIN_FALLIDO),
                eq("192.0.2.30"),
                any(Instant.class)
            )
        ).thenReturn(4L);

        when(eventoRepository
            .countByTipoEventoAndUsuarioIdAndFechaAfter(
                eq(TipoEvento.LOGIN_FALLIDO),
                eq(1L),
                any(Instant.class)
            )
        ).thenReturn(4L);

        deteccionService.analizarEvento(evento);

        verifyNoInteractions(alertaRepository);
    }

    @Test
    void debeDetectarFuerzaBrutaPorIp() {

        EventoAuditoria evento = crearEvento(
            TipoEvento.LOGIN_FALLIDO,
            NivelSeveridad.BAJA,
            "192.0.2.40",
            null
        );

        when(eventoRepository
            .countByTipoEventoAndDireccionIpAndFechaAfter(
                eq(TipoEvento.LOGIN_FALLIDO),
                eq("192.0.2.40"),
                any(Instant.class)
            )
        ).thenReturn(5L);

        deteccionService.analizarEvento(evento);

        ArgumentCaptor<AlertaSeguridad> captor =
            ArgumentCaptor.forClass(
                AlertaSeguridad.class
            );

        verify(alertaRepository)
            .save(captor.capture());

        AlertaSeguridad alerta = captor.getValue();

        assertEquals(
            TipoEvento.POSIBLE_FUERZA_BRUTA,
            alerta.getTipoEvento()
        );

        assertEquals(
            NivelSeveridad.ALTA,
            alerta.getSeveridad()
        );

        assertEquals(
            EstadoAlerta.PENDIENTE,
            alerta.getEstado()
        );

        assertEquals(
            "192.0.2.40",
            alerta.getDireccionIp()
        );

        assertEquals(
            5,
            alerta.getIntentosDetectados()
        );

        assertSame(
            evento,
            alerta.getEventoOrigen()
        );
    }

    @Test
    void debeDetectarFuerzaBrutaPorUsuario() {

        EventoAuditoria evento = crearEvento(
            TipoEvento.LOGIN_FALLIDO,
            NivelSeveridad.BAJA,
            null,
            10L
        );

        when(eventoRepository
            .countByTipoEventoAndUsuarioIdAndFechaAfter(
                eq(TipoEvento.LOGIN_FALLIDO),
                eq(10L),
                any(Instant.class)
            )
        ).thenReturn(6L);

        deteccionService.analizarEvento(evento);

        ArgumentCaptor<AlertaSeguridad> captor =
            ArgumentCaptor.forClass(
                AlertaSeguridad.class
            );

        verify(alertaRepository)
            .save(captor.capture());

        AlertaSeguridad alerta = captor.getValue();

        assertEquals(
            TipoEvento.POSIBLE_FUERZA_BRUTA,
            alerta.getTipoEvento()
        );

        assertEquals(
            NivelSeveridad.ALTA,
            alerta.getSeveridad()
        );

        assertEquals(
            10L,
            alerta.getUsuarioId()
        );

        assertEquals(
            6,
            alerta.getIntentosDetectados()
        );
    }

    @Test
    void noDebeDuplicarAlertaPorIp() {

        EventoAuditoria evento = crearEvento(
            TipoEvento.LOGIN_FALLIDO,
            NivelSeveridad.BAJA,
            "192.0.2.50",
            null
        );

        when(eventoRepository
            .countByTipoEventoAndDireccionIpAndFechaAfter(
                eq(TipoEvento.LOGIN_FALLIDO),
                eq("192.0.2.50"),
                any(Instant.class)
            )
        ).thenReturn(8L);

        when(alertaRepository
            .existsByTipoEventoAndDireccionIpAndFechaCreacionAfter(
                eq(TipoEvento.POSIBLE_FUERZA_BRUTA),
                eq("192.0.2.50"),
                any(Instant.class)
            )
        ).thenReturn(true);

        deteccionService.analizarEvento(evento);

        verify(alertaRepository, never())
            .save(any(AlertaSeguridad.class));
    }

    @Test
    void noDebeDuplicarAlertaPorUsuario() {

        EventoAuditoria evento = crearEvento(
            TipoEvento.LOGIN_FALLIDO,
            NivelSeveridad.BAJA,
            null,
            20L
        );

        when(eventoRepository
            .countByTipoEventoAndUsuarioIdAndFechaAfter(
                eq(TipoEvento.LOGIN_FALLIDO),
                eq(20L),
                any(Instant.class)
            )
        ).thenReturn(7L);

        when(alertaRepository
            .existsByTipoEventoAndUsuarioIdAndFechaCreacionAfter(
                eq(TipoEvento.POSIBLE_FUERZA_BRUTA),
                eq(20L),
                any(Instant.class)
            )
        ).thenReturn(true);

        deteccionService.analizarEvento(evento);

        verify(alertaRepository, never())
            .save(any(AlertaSeguridad.class));
    }

    @Test
    void debeGenerarAlertaParaEventoDeSeveridadAlta() {

        EventoAuditoria evento = crearEvento(
            TipoEvento.CAMBIO_ROL,
            NivelSeveridad.ALTA,
            "192.0.2.60",
            30L
        );

        deteccionService.analizarEvento(evento);

        ArgumentCaptor<AlertaSeguridad> captor =
            ArgumentCaptor.forClass(
                AlertaSeguridad.class
            );

        verify(alertaRepository)
            .save(captor.capture());

        AlertaSeguridad alerta = captor.getValue();

        assertEquals(
            TipoEvento.CAMBIO_ROL,
            alerta.getTipoEvento()
        );

        assertEquals(
            NivelSeveridad.ALTA,
            alerta.getSeveridad()
        );

        assertEquals(
            EstadoAlerta.PENDIENTE,
            alerta.getEstado()
        );

        assertSame(
            evento,
            alerta.getEventoOrigen()
        );
    }

    @Test
    void debeGenerarAlertaParaEventoCritico() {

        EventoAuditoria evento = crearEvento(
            TipoEvento.ACTIVIDAD_SOSPECHOSA,
            NivelSeveridad.CRITICA,
            "192.0.2.70",
            40L
        );

        deteccionService.analizarEvento(evento);

        ArgumentCaptor<AlertaSeguridad> captor =
            ArgumentCaptor.forClass(
                AlertaSeguridad.class
            );

        verify(alertaRepository)
            .save(captor.capture());

        AlertaSeguridad alerta = captor.getValue();

        assertEquals(
            TipoEvento.ACTIVIDAD_SOSPECHOSA,
            alerta.getTipoEvento()
        );

        assertEquals(
            NivelSeveridad.CRITICA,
            alerta.getSeveridad()
        );

        assertEquals(
            EstadoAlerta.PENDIENTE,
            alerta.getEstado()
        );

        assertEquals(
            0,
            alerta.getIntentosDetectados()
        );

        assertSame(
            evento,
            alerta.getEventoOrigen()
        );
    }
}