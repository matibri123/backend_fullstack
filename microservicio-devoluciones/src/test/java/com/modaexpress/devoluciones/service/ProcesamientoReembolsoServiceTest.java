package com.modaexpress.devoluciones.service;

import com.modaexpress.devoluciones.dto.*;
import com.modaexpress.devoluciones.integration.PagosClient;
import com.modaexpress.devoluciones.exception.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;

import java.math.BigDecimal;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static org.junit.jupiter.api.Assertions.*;

class ProcesamientoReembolsoServiceTest {

    private ReembolsoTransaccionalService transaccional;
    private PagosClient pagos;
    private Authentication authentication;
    private ProcesamientoReembolsoService service;
    private OperacionReembolso operacion;

    @BeforeEach
    void preparar() {

        transaccional = mock(
            ReembolsoTransaccionalService.class
        );

        pagos = mock(PagosClient.class);

        authentication = mock(Authentication.class);

        service = new ProcesamientoReembolsoService(
            transaccional,
            pagos
        );

        operacion = new OperacionReembolso(
            1L,
            10L,
            20L,
            new BigDecimal("20000.00"),
            "CLP",
            "clave-prueba"
        );
    }

    @Test
    void ejecutaReembolsoAutorizado() {

        when(transaccional.prepararEjecucion(
            10L, authentication
        )).thenReturn(operacion);

        PagosClient.ResultadoReembolso resultado =
            new PagosClient.ResultadoReembolso(
                "PAGO-001",
                PagosClient.EstadoOperacion.CONFIRMADA,
                operacion.monto(),
                "CLP"
            );

        when(pagos.ejecutarReembolso(
            20L,
            operacion.monto(),
            "CLP",
            "clave-prueba"
        )).thenReturn(resultado);

        service.ejecutar(10L, authentication);

        verify(transaccional).registrarResultado(
            10L,
            resultado,
            authentication
        );
    }

    @Test
    void registraResultadoInciertoAnteErrorExterno() {

        when(transaccional.prepararEjecucion(
            10L, authentication
        )).thenReturn(operacion);

        when(pagos.ejecutarReembolso(
            anyLong(),
            any(BigDecimal.class),
            anyString(),
            anyString()
        )).thenThrow(
            new ServicioExternoNoDisponibleException(
                "Servicio no disponible"
            )
        );

        service.ejecutar(10L, authentication);

        verify(transaccional).registrarResultado(
            eq(10L),
            argThat(resultado ->
                resultado.estado()
                    == PagosClient.EstadoOperacion.INCIERTA
            ),
            eq(authentication)
        );
    }

    @Test
    void conciliacionConsultaSinEjecutarOtroPago() {

        when(transaccional.prepararConciliacion(
            10L, authentication
        )).thenReturn(operacion);

        PagosClient.ResultadoReembolso resultado =
            new PagosClient.ResultadoReembolso(
                "PAGO-002",
                PagosClient.EstadoOperacion.CONFIRMADA,
                operacion.monto(),
                "CLP"
            );

        when(pagos.consultarResultado(
            20L,
            "clave-prueba"
        )).thenReturn(resultado);

        service.conciliar(10L, authentication);

        verify(pagos).consultarResultado(
            20L,
            "clave-prueba"
        );

        verify(pagos, never()).ejecutarReembolso(
            anyLong(),
            any(BigDecimal.class),
            anyString(),
            anyString()
        );

        verify(transaccional).registrarResultado(
            10L,
            resultado,
            authentication
        );
    }

    @Test
    void impideEjecutarCuandoExisteConflicto() {

        when(transaccional.prepararEjecucion(
            10L, authentication
        )).thenThrow(
            new ConflictoDevolucionException(
                "Reembolso ya procesado"
            )
        );

        assertThrows(
            ConflictoDevolucionException.class,
            () -> service.ejecutar(
                10L,
                authentication
            )
        );

        verifyNoInteractions(pagos);
    }

    @Test
    void impideEjecutarSinAutorizacion() {

        when(transaccional.prepararEjecucion(
            10L, authentication
        )).thenThrow(
            new AccesoDenegadoException(
                "Acceso denegado"
            )
        );

        assertThrows(
            AccesoDenegadoException.class,
            () -> service.ejecutar(
                10L,
                authentication
            )
        );

        verifyNoInteractions(pagos);
    }
}
