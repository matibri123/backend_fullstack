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
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
@Primary
public class CambiosClientHttp implements CambiosClient {

    private static final Logger log = LoggerFactory.getLogger(CambiosClientHttp.class);
    private final RestClient restClient;

    public CambiosClientHttp(
            @Value("${backend.service.url:http://localhost:8081}") String backendUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(backendUrl)
                .build();
    }

    @Override
    public ResultadoCambio procesarCambio(
            Long devolucionId,
            Long pedidoId,
            List<ProductoCambio> productos,
            String claveIdempotencia) {

        Map<String, Object> body = new HashMap<>();
        body.put("devolucionId", devolucionId);
        body.put("pedidoId", pedidoId);
        body.put("productos", productos);

        String authHeader = obtenerAuthorizationHeaderActual();

        try {
            Map<String, Object> response = restClient.post()
                    .uri("/api/v1/pedidos/{pedidoId}/cambios", pedidoId)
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
                    : "CMB-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

            return new ResultadoCambio(referencia, EstadoCambio.CONFIRMADO);

        } catch (HttpClientErrorException ex) {
            log.warn("Cambio rechazado para devolucion {} / pedido {} (HTTP {}): {}",
                    devolucionId, pedidoId, ex.getStatusCode(), ex.getMessage());
            return new ResultadoCambio(null, EstadoCambio.RECHAZADO);

        } catch (Exception ex) {
            log.warn("Error de comunicacion al procesar cambio para devolucion {}: {}",
                    devolucionId, ex.getMessage());
            return new ResultadoCambio(null, EstadoCambio.INCIERTO);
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