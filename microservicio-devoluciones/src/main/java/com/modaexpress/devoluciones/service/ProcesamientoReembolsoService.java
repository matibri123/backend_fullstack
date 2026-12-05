package com.modaexpress.devoluciones.service;

import com.modaexpress.devoluciones.dto.OperacionReembolso;
import com.modaexpress.devoluciones.dto.ReembolsoResponse;
import com.modaexpress.devoluciones.integration.PagosClient;

import org.springframework.stereotype.Service;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class ProcesamientoReembolsoService {

    private static final Logger LOGGER =
        LoggerFactory.getLogger(
            ProcesamientoReembolsoService.class
        );

    private final ReembolsoTransaccionalService
        transaccionalService;

    private final PagosClient pagosClient;

    public ProcesamientoReembolsoService(
            ReembolsoTransaccionalService transaccionalService,
            PagosClient pagosClient) {

        this.transaccionalService = transaccionalService;
        this.pagosClient = pagosClient;
    }

    @Transactional(propagation = Propagation.NEVER)
    public ReembolsoResponse ejecutar(
            Long devolucionId,
            Authentication authentication) {

        OperacionReembolso operacion =
            transaccionalService.prepararEjecucion(
                devolucionId,
                authentication
            );

        PagosClient.ResultadoReembolso resultado;

        try {

            resultado = pagosClient.ejecutarReembolso(
                operacion.pagoId(),
                operacion.monto(),
                operacion.moneda(),
                operacion.claveIdempotencia()
            );

        } catch (RuntimeException exception) {

            LOGGER.warn(
                "Resultado de reembolso incierto. ID={}",
                operacion.reembolsoId()
            );

            resultado = resultadoIncierto(operacion);
        }

        return transaccionalService.registrarResultado(
            devolucionId,
            resultado,
            authentication
        );
    }

    @Transactional(propagation = Propagation.NEVER)
    public ReembolsoResponse conciliar(
            Long devolucionId,
            Authentication authentication) {

        OperacionReembolso operacion =
            transaccionalService.prepararConciliacion(
                devolucionId,
                authentication
            );

        PagosClient.ResultadoReembolso resultado;

        try {

            resultado = pagosClient.consultarResultado(
                operacion.pagoId(),
                operacion.claveIdempotencia()
            );

        } catch (RuntimeException exception) {

            LOGGER.warn(
                "Conciliacion no disponible. ID={}",
                operacion.reembolsoId()
            );

            resultado = resultadoIncierto(operacion);
        }

        return transaccionalService.registrarResultado(
            devolucionId,
            resultado,
            authentication
        );
    }

    private PagosClient.ResultadoReembolso resultadoIncierto(
            OperacionReembolso operacion) {

        return new PagosClient.ResultadoReembolso(
            null,
            PagosClient.EstadoOperacion.INCIERTA,
            operacion.monto(),
            operacion.moneda()
        );
    }
}
