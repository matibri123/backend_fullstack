package com.modaexpress.devoluciones.integration;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Component
@Primary
public class InventarioClientHttp implements InventarioClient {

    private static final Logger log = LoggerFactory.getLogger(InventarioClientHttp.class);
    private final RestClient restClient;

    public InventarioClientHttp(
            @Value("${inventario.service.url:http://localhost:8083}") String inventarioUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(inventarioUrl)
                .build();
    }

    @Override
    public ResultadoReposicion reincorporarProducto(
            Long devolucionId,
            Long detalleDevolucionId,
            String productoId,
            String talla,
            Integer cantidad,
            String claveIdempotencia) {

        Map<String, Object> body = new HashMap<>();
        body.put("devolucionId", devolucionId);
        body.put("detalleDevolucionId", detalleDevolucionId);
        body.put("productoId", productoId);
        body.put("talla", talla);
        body.put("cantidad", cantidad);
        body.put("motivo", "Devolucion #" + devolucionId + " (detalle #" + detalleDevolucionId + ")");

        String authHeader = obtenerAuthorizationHeaderActual();

        try {
            Map<String, Object> response = restClient.post()
                    .uri("/api/v1/inventario/{productoId}/entrada", productoId)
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

            String referencia = (response != null && response.get("referencia") != null)
                    ? response.get("referencia").toString()
                    : "INV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

            return new ResultadoReposicion(referencia, EstadoReposicion.CONFIRMADA);

        } catch (HttpClientErrorException ex) {
            log.warn("Inventario rechazo la reposicion para producto {} (HTTP {}): {}",
                    productoId, ex.getStatusCode(), ex.getMessage());
            return new ResultadoReposicion(null, EstadoReposicion.RECHAZADA);

        } catch (Exception ex) {
            log.warn("Error de comunicacion con Inventario (8083) para producto {}: {}",
                    productoId, ex.getMessage());
            return new ResultadoReposicion(null, EstadoReposicion.INCIERTA);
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