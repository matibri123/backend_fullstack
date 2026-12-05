package com.modaexpress.auditoria.service;

import com.modaexpress.auditoria.dto.AlertaResponse;
import com.modaexpress.auditoria.dto.RevisarAlertaRequest;
import com.modaexpress.auditoria.model.*;
import com.modaexpress.auditoria.repository.AlertaSeguridadRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AlertaServiceTest {

    private AlertaSeguridadRepository alertaRepository;
    private AlertaService alertaService;

    @BeforeEach
    void configurar() {

        alertaRepository =
            mock(AlertaSeguridadRepository.class);

        alertaService = new AlertaService(
            alertaRepository
        );
    }

    private AlertaSeguridad crearAlerta(
            EstadoAlerta estado) {

        EventoAuditoria evento =
            new EventoAuditoria();

        evento.setTipoEvento(TipoEvento.LOGIN_FALLIDO);
        evento.setSeveridad(NivelSeveridad.BAJA);
        evento.setMicroservicio("backend-fullstack");
        evento.setUsuarioId(1L);
        evento.setDireccionIp("192.0.2.50");
        evento.setAccion("INICIAR_SESION");
        evento.setResultado("FALLIDO");
        evento.setCorrelationId("TEST-ALERTA-001");

        AlertaSeguridad alerta =
            new AlertaSeguridad();

        alerta.setEventoOrigen(evento);
        alerta.setTipoEvento(TipoEvento.POSIBLE_FUERZA_BRUTA);
        alerta.setSeveridad(NivelSeveridad.ALTA);
        alerta.setEstado(estado);
        alerta.setTitulo("Posible ataque de fuerza bruta");
        alerta.setDescripcion("Multiples intentos fallidos");
        alerta.setDireccionIp("192.0.2.50");
        alerta.setUsuarioId(1L);
        alerta.setIntentosDetectados(5);

        return alerta;
    }

    @Test
    void debeListarAlertasPaginadas() {

        Pageable pageable = PageRequest.of(0, 10);

        Page<AlertaSeguridad> pagina =
            new PageImpl<>(
                List.of(crearAlerta(EstadoAlerta.PENDIENTE)),
                pageable,
                1
            );

        when(alertaRepository.findAll(pageable))
            .thenReturn(pagina);

        Page<AlertaResponse> resultado =
            alertaService.listarAlertas(pageable);

        assertEquals(
            1,
            resultado.getTotalElements()
        );

        assertEquals(
            EstadoAlerta.PENDIENTE,
            resultado.getContent().get(0).estado()
        );

        verify(alertaRepository)
            .findAll(pageable);
    }

    @Test
    void debeBuscarAlertaPorId() {

        when(alertaRepository.findById(1L))
            .thenReturn(
                Optional.of(
                    crearAlerta(EstadoAlerta.PENDIENTE)
                )
            );

        AlertaResponse respuesta =
            alertaService.buscarPorId(1L);

        assertNotNull(respuesta);

        assertEquals(
            TipoEvento.POSIBLE_FUERZA_BRUTA,
            respuesta.tipoEvento()
        );

        assertEquals(
            NivelSeveridad.ALTA,
            respuesta.severidad()
        );

        verify(alertaRepository)
            .findById(1L);
    }

    @Test
    void debeLanzar404SiAlertaNoExiste() {

        when(alertaRepository.findById(999L))
            .thenReturn(Optional.empty());

        ResponseStatusException excepcion =
            assertThrows(
                ResponseStatusException.class,
                () -> alertaService.buscarPorId(999L)
            );

        assertEquals(
            HttpStatus.NOT_FOUND,
            excepcion.getStatusCode()
        );

        assertEquals(
            "Alerta de seguridad no encontrada",
            excepcion.getReason()
        );
    }

    @Test
    void debeFiltrarAlertasPorEstado() {

        Pageable pageable = PageRequest.of(0, 10);

        Page<AlertaSeguridad> pagina =
            new PageImpl<>(
                List.of(crearAlerta(EstadoAlerta.PENDIENTE)),
                pageable,
                1
            );

        when(alertaRepository.findByEstado(
            EstadoAlerta.PENDIENTE,
            pageable
        )).thenReturn(pagina);

        Page<AlertaResponse> resultado =
            alertaService.buscarPorEstado(
                EstadoAlerta.PENDIENTE,
                pageable
            );

        assertEquals(
            1,
            resultado.getTotalElements()
        );

        assertEquals(
            EstadoAlerta.PENDIENTE,
            resultado.getContent().get(0).estado()
        );

        verify(alertaRepository)
            .findByEstado(
                EstadoAlerta.PENDIENTE,
                pageable
            );
    }

    @Test
    void debeFiltrarAlertasPorSeveridad() {

        Pageable pageable = PageRequest.of(0, 10);

        Page<AlertaSeguridad> pagina =
            new PageImpl<>(
                List.of(crearAlerta(EstadoAlerta.PENDIENTE)),
                pageable,
                1
            );

        when(alertaRepository.findBySeveridad(
            NivelSeveridad.ALTA,
            pageable
        )).thenReturn(pagina);

        Page<AlertaResponse> resultado =
            alertaService.buscarPorSeveridad(
                NivelSeveridad.ALTA,
                pageable
            );

        assertEquals(
            1,
            resultado.getTotalElements()
        );

        assertEquals(
            NivelSeveridad.ALTA,
            resultado.getContent().get(0).severidad()
        );

        verify(alertaRepository)
            .findBySeveridad(
                NivelSeveridad.ALTA,
                pageable
            );
    }

    @Test
    void debeCambiarAlertaAEnRevision() {

        AlertaSeguridad alerta =
            crearAlerta(EstadoAlerta.PENDIENTE);

        when(alertaRepository.findById(1L))
            .thenReturn(Optional.of(alerta));

        when(alertaRepository.save(alerta))
            .thenReturn(alerta);

        RevisarAlertaRequest request =
            new RevisarAlertaRequest(
                EstadoAlerta.EN_REVISION,
                "Investigando incidente de seguridad"
            );

        AlertaResponse respuesta =
            alertaService.revisarAlerta(
                1L,
                request,
                "admin@modaexpress.cl"
            );

        assertEquals(
            EstadoAlerta.EN_REVISION,
            respuesta.estado()
        );

        assertEquals(
            "Investigando incidente de seguridad",
            alerta.getObservaciones()
        );

        assertEquals(
            "admin@modaexpress.cl",
            alerta.getRevisadoPor()
        );

        assertNotNull(
            alerta.getFechaRevision()
        );

        verify(alertaRepository)
            .save(alerta);
    }

    @Test
    void debeResolverAlerta() {

        AlertaSeguridad alerta =
            crearAlerta(EstadoAlerta.EN_REVISION);

        when(alertaRepository.findById(1L))
            .thenReturn(Optional.of(alerta));

        when(alertaRepository.save(alerta))
            .thenReturn(alerta);

        RevisarAlertaRequest request =
            new RevisarAlertaRequest(
                EstadoAlerta.RESUELTA,
                "Incidente investigado y controlado"
            );

        AlertaResponse respuesta =
            alertaService.revisarAlerta(
                1L,
                request,
                "admin@modaexpress.cl"
            );

        assertEquals(
            EstadoAlerta.RESUELTA,
            respuesta.estado()
        );

        assertEquals(
            "admin@modaexpress.cl",
            alerta.getRevisadoPor()
        );

        assertEquals(
            "Incidente investigado y controlado",
            alerta.getObservaciones()
        );

        assertNotNull(
            alerta.getFechaRevision()
        );

        verify(alertaRepository)
            .save(alerta);
    }

    @Test
    void noDebeModificarUnaAlertaResuelta() {

        AlertaSeguridad alerta =
            crearAlerta(EstadoAlerta.RESUELTA);

        when(alertaRepository.findById(1L))
            .thenReturn(Optional.of(alerta));

        RevisarAlertaRequest request =
            new RevisarAlertaRequest(
                EstadoAlerta.EN_REVISION,
                "Intento de modificar alerta resuelta"
            );

        ResponseStatusException excepcion =
            assertThrows(
                ResponseStatusException.class,
                () -> alertaService.revisarAlerta(
                    1L,
                    request,
                    "admin@modaexpress.cl"
                )
            );

        assertEquals(
            HttpStatus.CONFLICT,
            excepcion.getStatusCode()
        );

        assertEquals(
            EstadoAlerta.RESUELTA,
            alerta.getEstado()
        );

        verify(alertaRepository, never())
            .save(any(AlertaSeguridad.class));
    }

    @Test
    void noDebeRegresarAlEstadoPendiente() {

        AlertaSeguridad alerta =
            crearAlerta(EstadoAlerta.EN_REVISION);

        when(alertaRepository.findById(1L))
            .thenReturn(Optional.of(alerta));

        RevisarAlertaRequest request =
            new RevisarAlertaRequest(
                EstadoAlerta.PENDIENTE,
                "Intento de regresar al estado pendiente"
            );

        ResponseStatusException excepcion =
            assertThrows(
                ResponseStatusException.class,
                () -> alertaService.revisarAlerta(
                    1L,
                    request,
                    "admin@modaexpress.cl"
                )
            );

        assertEquals(
            HttpStatus.BAD_REQUEST,
            excepcion.getStatusCode()
        );

        assertEquals(
            EstadoAlerta.EN_REVISION,
            alerta.getEstado()
        );

        verify(alertaRepository, never())
            .save(any(AlertaSeguridad.class));
    }

    @Test
    void noDebeRevisarAlertaSinAdministrador() {

        AlertaSeguridad alerta =
            crearAlerta(EstadoAlerta.PENDIENTE);

        when(alertaRepository.findById(1L))
            .thenReturn(Optional.of(alerta));

        RevisarAlertaRequest request =
            new RevisarAlertaRequest(
                EstadoAlerta.EN_REVISION,
                "Revision sin administrador"
            );

        ResponseStatusException excepcion =
            assertThrows(
                ResponseStatusException.class,
                () -> alertaService.revisarAlerta(
                    1L,
                    request,
                    null
                )
            );

        assertEquals(
            HttpStatus.UNAUTHORIZED,
            excepcion.getStatusCode()
        );

        assertEquals(
            EstadoAlerta.PENDIENTE,
            alerta.getEstado()
        );

        verify(alertaRepository, never())
            .save(any(AlertaSeguridad.class));
    }

    @Test
    void noDebeRevisarUnaAlertaInexistente() {

        when(alertaRepository.findById(999L))
            .thenReturn(Optional.empty());

        RevisarAlertaRequest request =
            new RevisarAlertaRequest(
                EstadoAlerta.EN_REVISION,
                "Revision de alerta inexistente"
            );

        ResponseStatusException excepcion =
            assertThrows(
                ResponseStatusException.class,
                () -> alertaService.revisarAlerta(
                    999L,
                    request,
                    "admin@modaexpress.cl"
                )
            );

        assertEquals(
            HttpStatus.NOT_FOUND,
            excepcion.getStatusCode()
        );

        verify(alertaRepository, never())
            .save(any(AlertaSeguridad.class));
    }
}