package com.modaexpress.auditoria.service;

import com.modaexpress.auditoria.dto.EstadisticasResponse;
import com.modaexpress.auditoria.model.*;
import com.modaexpress.auditoria.repository.EventoAuditoriaRepository;
import com.modaexpress.auditoria.repository.AlertaSeguridadRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EstadisticasServiceTest {

    private EventoAuditoriaRepository eventoRepository;
    private AlertaSeguridadRepository alertaRepository;
    private EstadisticasService estadisticasService;

    @BeforeEach
    void configurar() {

        eventoRepository =
            mock(EventoAuditoriaRepository.class);

        alertaRepository =
            mock(AlertaSeguridadRepository.class);

        estadisticasService = new EstadisticasService(
            eventoRepository,
            alertaRepository
        );
    }

    @Test
    void debeContabilizarTotalDeEventos() {

        when(eventoRepository.count())
            .thenReturn(100L);

        EstadisticasResponse resultado =
            estadisticasService.obtenerEstadisticas();

        assertEquals(
            100L,
            resultado.totalEventos()
        );

        verify(eventoRepository).count();
    }

    @Test
    void debeContabilizarEventosUltimas24Horas() {

        when(eventoRepository.countByFechaAfter(
            any(Instant.class)
        )).thenReturn(25L);

        Instant limiteInferior =
            Instant.now().minus(24, ChronoUnit.HOURS);

        EstadisticasResponse resultado =
            estadisticasService.obtenerEstadisticas();

        Instant limiteSuperior =
            Instant.now().minus(24, ChronoUnit.HOURS);

        ArgumentCaptor<Instant> captor =
            ArgumentCaptor.forClass(Instant.class);

        verify(eventoRepository)
            .countByFechaAfter(captor.capture());

        Instant fechaConsultada = captor.getValue();

        assertEquals(
            25L,
            resultado.eventosUltimas24Horas()
        );

        assertFalse(
            fechaConsultada.isBefore(limiteInferior)
        );

        assertFalse(
            fechaConsultada.isAfter(limiteSuperior)
        );
    }

    @Test
    void debeContabilizarLoginExitososYFallidos() {

        when(eventoRepository.countByTipoEvento(
            TipoEvento.LOGIN_EXITOSO
        )).thenReturn(30L);

        when(eventoRepository.countByTipoEvento(
            TipoEvento.LOGIN_FALLIDO
        )).thenReturn(12L);

        EstadisticasResponse resultado =
            estadisticasService.obtenerEstadisticas();

        assertEquals(
            30L,
            resultado.loginExitosos()
        );

        assertEquals(
            12L,
            resultado.loginFallidos()
        );
    }

    @Test
    void debeContabilizarAccesosDenegados() {

        when(eventoRepository.countByTipoEvento(
            TipoEvento.ACCESO_DENEGADO
        )).thenReturn(9L);

        EstadisticasResponse resultado =
            estadisticasService.obtenerEstadisticas();

        assertEquals(
            9L,
            resultado.accesosDenegados()
        );
    }

    @Test
    void debeContabilizarTokensInvalidos() {

        when(eventoRepository.countByTipoEvento(
            TipoEvento.TOKEN_INVALIDO
        )).thenReturn(7L);

        EstadisticasResponse resultado =
            estadisticasService.obtenerEstadisticas();

        assertEquals(
            7L,
            resultado.tokensInvalidos()
        );
    }

    @Test
    void debeContabilizarTotalDeAlertas() {

        when(alertaRepository.count())
            .thenReturn(15L);

        EstadisticasResponse resultado =
            estadisticasService.obtenerEstadisticas();

        assertEquals(
            15L,
            resultado.totalAlertas()
        );

        verify(alertaRepository).count();
    }

    @Test
    void debeContabilizarAlertasPorEstado() {

        when(alertaRepository.countByEstado(
            EstadoAlerta.PENDIENTE
        )).thenReturn(5L);

        when(alertaRepository.countByEstado(
            EstadoAlerta.EN_REVISION
        )).thenReturn(3L);

        when(alertaRepository.countByEstado(
            EstadoAlerta.RESUELTA
        )).thenReturn(7L);

        EstadisticasResponse resultado =
            estadisticasService.obtenerEstadisticas();

        assertEquals(
            5L,
            resultado.alertasPendientes()
        );

        assertEquals(
            3L,
            resultado.alertasEnRevision()
        );

        assertEquals(
            7L,
            resultado.alertasResueltas()
        );
    }

    @Test
    void debeContabilizarAlertasPorSeveridad() {

        when(alertaRepository.countBySeveridad(
            NivelSeveridad.CRITICA
        )).thenReturn(2L);

        when(alertaRepository.countBySeveridad(
            NivelSeveridad.ALTA
        )).thenReturn(8L);

        EstadisticasResponse resultado =
            estadisticasService.obtenerEstadisticas();

        assertEquals(
            2L,
            resultado.alertasCriticas()
        );

        assertEquals(
            8L,
            resultado.alertasAltas()
        );
    }

    @Test
    void debeGenerarDistribucionDeEventos() {

        when(eventoRepository.countBySeveridad(
            NivelSeveridad.INFORMATIVA
        )).thenReturn(20L);

        when(eventoRepository.countBySeveridad(
            NivelSeveridad.BAJA
        )).thenReturn(15L);

        when(eventoRepository.countBySeveridad(
            NivelSeveridad.MEDIA
        )).thenReturn(10L);

        when(eventoRepository.countBySeveridad(
            NivelSeveridad.ALTA
        )).thenReturn(4L);

        when(eventoRepository.countBySeveridad(
            NivelSeveridad.CRITICA
        )).thenReturn(1L);

        when(eventoRepository.countByTipoEvento(
            TipoEvento.LOGIN_FALLIDO
        )).thenReturn(15L);

        when(eventoRepository.countByTipoEvento(
            TipoEvento.ACTIVIDAD_SOSPECHOSA
        )).thenReturn(1L);

        EstadisticasResponse resultado =
            estadisticasService.obtenerEstadisticas();

        assertEquals(
            NivelSeveridad.values().length,
            resultado.eventosPorSeveridad().size()
        );

        assertEquals(
            TipoEvento.values().length,
            resultado.eventosPorTipo().size()
        );

        assertEquals(
            20L,
            resultado.eventosPorSeveridad()
                .get(NivelSeveridad.INFORMATIVA)
        );

        assertEquals(
            15L,
            resultado.eventosPorSeveridad()
                .get(NivelSeveridad.BAJA)
        );

        assertEquals(
            10L,
            resultado.eventosPorSeveridad()
                .get(NivelSeveridad.MEDIA)
        );

        assertEquals(
            4L,
            resultado.eventosPorSeveridad()
                .get(NivelSeveridad.ALTA)
        );

        assertEquals(
            1L,
            resultado.eventosPorSeveridad()
                .get(NivelSeveridad.CRITICA)
        );

        assertEquals(
            15L,
            resultado.eventosPorTipo()
                .get(TipoEvento.LOGIN_FALLIDO)
        );

        assertEquals(
            1L,
            resultado.eventosPorTipo()
                .get(TipoEvento.ACTIVIDAD_SOSPECHOSA)
        );

        for (NivelSeveridad severidad :
                NivelSeveridad.values()) {

            verify(eventoRepository)
                .countBySeveridad(severidad);
        }

        for (TipoEvento tipo : TipoEvento.values()) {

            verify(eventoRepository)
                .countByTipoEvento(tipo);
        }
    }

    @Test
    void debeGenerarEstadisticasSinRegistros() {

        EstadisticasResponse resultado =
            estadisticasService.obtenerEstadisticas();

        assertNotNull(resultado);

        assertEquals(0L, resultado.totalEventos());
        assertEquals(0L, resultado.eventosUltimas24Horas());
        assertEquals(0L, resultado.loginExitosos());
        assertEquals(0L, resultado.loginFallidos());
        assertEquals(0L, resultado.accesosDenegados());
        assertEquals(0L, resultado.tokensInvalidos());
        assertEquals(0L, resultado.totalAlertas());
        assertEquals(0L, resultado.alertasPendientes());
        assertEquals(0L, resultado.alertasEnRevision());
        assertEquals(0L, resultado.alertasResueltas());
        assertEquals(0L, resultado.alertasCriticas());
        assertEquals(0L, resultado.alertasAltas());

        assertEquals(
            NivelSeveridad.values().length,
            resultado.eventosPorSeveridad().size()
        );

        assertEquals(
            TipoEvento.values().length,
            resultado.eventosPorTipo().size()
        );

        assertTrue(
            resultado.eventosPorSeveridad()
                .values()
                .stream()
                .allMatch(valor -> valor == 0L)
        );

        assertTrue(
            resultado.eventosPorTipo()
                .values()
                .stream()
                .allMatch(valor -> valor == 0L)
        );
    }
}