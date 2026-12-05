package com.modaexpress.devoluciones.integration;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Component
@Primary
public class PagosClientHttp implements PagosClient {

    private static final Logger log = LoggerFactory.getLogger(PagosClientHttp.class);
    private final RestClient restClient;

    public PagosClientHttp(
            @Value("${backend.service.url:http://localhost:8081}") String backendUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(backendUrl)
                .build();
    }

    @Override
    public PagoVerificado consultarPago(Long pagoId) {
        String authHeader = obtenerAuthorizationHeaderActual();

        try {
            PagoVerificado pago = restClient.get()
                    .uri("/api/v1/pagos/{pagoId}", pagoId)
                    .headers(headers -> {
                        if (authHeader != null && !authHeader.isBlank()) {
                            headers.set(HttpHeaders.AUTHORIZATION, authHeader);
                        }
                    })
                    .retrieve()
                    .body(PagoVerificado.class);

            if (pago == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Pago no encontrado: " + pagoId);
            }
            return pago;

        } catch (HttpClientErrorException.NotFound ex) {
            log.warn("Pago {} no encontrado en backend (8081)", pagoId);
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Pago no encontrado: " + pagoId, ex);

        } catch (HttpClientErrorException ex) {
            log.warn("Error HTTP al consultar pago {} en backend (8081): {}", pagoId, ex.getStatusCode());
            throw new ResponseStatusException(ex.getStatusCode(), "Error al verificar el pago", ex);

        } catch (Exception ex) {
            log.error("Error de comunicacion con backend (8081) al consultar pago {}: {}", pagoId, ex.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Servicio de pagos no disponible", ex);
        }
    }

    @Override
    public ResultadoReembolso ejecutarReembolso(
            Long pagoId,
            BigDecimal monto,
            String moneda,
            String claveIdempotencia) {

        Map<String, Object> body = new HashMap<>();
        body.put("pagoId", pagoId);
        body.put("monto", monto);
        body.put("moneda", moneda);

        String authHeader = obtenerAuthorizationHeaderActual();

        try {
            Map<String, Object> response = restClient.post()
                    .uri("/api/v1/pagos/{pagoId}/reembolsos", pagoId)
                    .headers(headers -> {
                        if (authHeader != null && !authHeader.isBlank()) {
                            headers.set(HttpHeaders.AUTHORIZATION, authHeader);
                        }
                        if (claveIdempotencia != null && !claveIdempotencia.isBlank()) {
                            headers.set("Idempotency-Key", claveIdempotencia);
                        }
                    })
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});

            String referencia = (response != null && response.get("referenciaExterna") != null)
                    ? response.get("referenciaExterna").toString()
                    : "RMB-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

            return new ResultadoReembolso(referencia, EstadoOperacion.CONFIRMADA, monto, moneda);

        } catch (HttpClientErrorException ex) {
            log.warn("Reembolso rechazado para pago {} (HTTP {}): {}", pagoId, ex.getStatusCode(), ex.getMessage());
            return new ResultadoReembolso(null, EstadoOperacion.RECHAZADA, monto, moneda);

        } catch (Exception ex) {
            log.warn("Error de comunicacion al ejecutar reembolso para pago {}: {}", pagoId, ex.getMessage());
            return new ResultadoReembolso(null, EstadoOperacion.INCIERTA, monto, moneda);
        }
    }

    @Override
    public ResultadoReembolso consultarResultado(Long pagoId, String claveIdempotencia) {
        String authHeader = obtenerAuthorizationHeaderActual();

        try {
            ResultadoReembolso resultado = restClient.get()
                    .uri("/api/v1/pagos/{pagoId}/reembolsos/{claveIdempotencia}", pagoId, claveIdempotencia)
                    .headers(headers -> {
                        if (authHeader != null && !authHeader.isBlank()) {
                            headers.set(HttpHeaders.AUTHORIZATION, authHeader);
                        }
                    })
                    .retrieve()
                    .body(ResultadoReembolso.class);

            if (resultado != null) {
                return resultado;
            }
            return new ResultadoReembolso(null, EstadoOperacion.PENDIENTE, BigDecimal.ZERO, "CLP");

        } catch (HttpClientErrorException.NotFound ex) {
            return new ResultadoReembolso(null, EstadoOperacion.RECHAZADA, BigDecimal.ZERO, "CLP");

        } catch (Exception ex) {
            log.warn("No se pudo consultar resultado de reembolso para pago {}: {}", pagoId, ex.getMessage());
            return new ResultadoReembolso(null, EstadoOperacion.INCIERTA, BigDecimal.ZERO, "CLP");
        }
    }

    private String obtenerAuthorizationHeaderActual() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            HttpServletRequest request = attrs.getRequest();
            return request.getHeader(HttpHeaders.AUTHORIZATION);
        }
        return null;
    }
}