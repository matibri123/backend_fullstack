package com.backend.backend.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@Component
public class PagoClient {

    private final RestClient restClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public record ProcesarPagoPayload(
            Long boletaId,
            String referenciaOrden,
            Integer monto,
            String metodoPago,
            String ultimosDigitos,
            String cvv,
            Boolean forzarRechazo
    ) {}

    public record PagoRespuesta(
            Long id,
            String codigoTransaccion,
            Long boletaId,
            Integer monto,
            String metodoPago,
            String estado,
            String mensajeGateway
    ) {}

    public PagoClient(@Value("${pagos.service.url:http://localhost:8084}") String pagosUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(pagosUrl)
                .build();
    }

    public PagoRespuesta procesarPago(String referenciaOrden,
                                      int monto,
                                      String metodoPago,
                                      String ultimosDigitos,
                                      Boolean forzarRechazo) {
        return procesarPago(referenciaOrden, monto, metodoPago, ultimosDigitos, null, forzarRechazo);
    }

    public PagoRespuesta procesarPago(String referenciaOrden,
                                      int monto,
                                      String metodoPago,
                                      String ultimosDigitos,
                                      String cvv,
                                      Boolean forzarRechazo) {
        String metodoNormalizado = (metodoPago == null || metodoPago.isBlank())
                ? "WEBPAY"
                : metodoPago.trim().toUpperCase();

        ProcesarPagoPayload payload = new ProcesarPagoPayload(
                null,
                referenciaOrden,
                monto,
                metodoNormalizado,
                ultimosDigitos,
                cvv,
                Boolean.TRUE.equals(forzarRechazo)
        );

        try {
            return restClient.post()
                    .uri("/api/v1/pagos/procesar")
                    .header(HttpHeaders.AUTHORIZATION, obtenerBearerActual())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(PagoRespuesta.class);
        } catch (HttpClientErrorException e) {
            throw traducirErrorHttp(e);
        } catch (ResourceAccessException e) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "El microservicio de pagos (8084) no está disponible."
            );
        }
    }

    public void asociarBoleta(Long pagoId, Long boletaId) {
        if (pagoId == null || boletaId == null) return;
        try {
            restClient.patch()
                    .uri("/api/v1/pagos/{id}/boleta/{boletaId}", pagoId, boletaId)
                    .header(HttpHeaders.AUTHORIZATION, obtenerBearerActual())
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException e) {
            throw traducirErrorHttp(e);
        } catch (ResourceAccessException e) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "No se pudo vincular el pago con la boleta en el microservicio de pagos."
            );
        }
    }

    public void reembolsarPorId(Long pagoId, String motivo) {
        if (pagoId == null) return;
        try {
            restClient.post()
                    .uri("/api/v1/pagos/{id}/reembolsar", pagoId)
                    .header(HttpHeaders.AUTHORIZATION, obtenerBearerActual())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("motivo", motivo))
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ignored) {
            // Evita enmascarar la excepción original durante compensación
        }
    }

    public void reembolsarPorBoleta(Long boletaId, String motivo) {
        if (boletaId == null) return;
        try {
            restClient.post()
                    .uri("/api/v1/pagos/boleta/{boletaId}/reembolsar", boletaId)
                    .header(HttpHeaders.AUTHORIZATION, obtenerBearerActual())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("motivo", motivo))
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.NotFound ignored) {
            // Si la boleta es antigua y no tiene pago en 8084, permite continuar la cancelación
        } catch (HttpClientErrorException e) {
            throw traducirErrorHttp(e);
        } catch (ResourceAccessException e) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "No se pudo conectar con el microservicio de pagos para procesar el reembolso."
            );
        }
    }

    private String obtenerBearerActual() {
        var attrs = RequestContextHolder.getRequestAttributes();
        if (attrs instanceof ServletRequestAttributes servletAttrs) {
            HttpServletRequest request = servletAttrs.getRequest();
            String auth = request.getHeader(HttpHeaders.AUTHORIZATION);
            if (auth != null) {
                return auth;
            }
        }
        return "";
    }

    private ResponseStatusException traducirErrorHttp(HttpClientErrorException e) {
        HttpStatus status = HttpStatus.valueOf(e.getStatusCode().value());
        String mensaje = "Error en pasarela de pagos (" + status.value() + ")";
        try {
            JsonNode root = objectMapper.readTree(e.getResponseBodyAsString());
            if (root.has("message")) {
                mensaje = root.get("message").asText();
            }
        } catch (Exception ignored) {}
        return new ResponseStatusException(status, mensaje);
    }
}