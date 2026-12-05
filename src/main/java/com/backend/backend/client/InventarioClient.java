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

import java.util.List;
import java.util.Map;

@Component
public class InventarioClient {

    private final RestClient restClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public record ItemReservaPayload(String productoId, String talla, String color, Integer cantidad) {}
    public record ReservaPayload(String referenciaOrden, List<ItemReservaPayload> items) {}
    public record ReservaRespuesta(Long id, String referenciaOrden, String estado) {}
    public record InventarioItemRespuesta(Long id, String productoId, String talla, String color, Integer stockDisponible) {}

    public InventarioClient(@Value("${inventario.service.url:http://localhost:8083}") String inventarioUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(inventarioUrl)
                .build();
    }

    public ReservaRespuesta reservar(String referenciaOrden, List<ItemReservaPayload> items) {
        try {
            return restClient.post()
                    .uri("/api/v1/inventario/reservas")
                    .header(HttpHeaders.AUTHORIZATION, obtenerBearerActual())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new ReservaPayload(referenciaOrden, items))
                    .retrieve()
                    .body(ReservaRespuesta.class);
        } catch (HttpClientErrorException e) {
            throw traducirErrorHttp(e);
        } catch (ResourceAccessException e) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "El microservicio de inventario (8083) no está disponible."
            );
        }
    }

    public void confirmarReserva(Long reservaId) {
        if (reservaId == null) return;
        try {
            restClient.post()
                    .uri("/api/v1/inventario/reservas/{id}/confirmar", reservaId)
                    .header(HttpHeaders.AUTHORIZATION, obtenerBearerActual())
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException e) {
            throw traducirErrorHttp(e);
        } catch (ResourceAccessException e) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "No se pudo confirmar la reserva en el microservicio de inventario."
            );
        }
    }

    public void liberarReserva(Long reservaId) {
        if (reservaId == null) return;
        try {
            restClient.post()
                    .uri("/api/v1/inventario/reservas/{id}/liberar", reservaId)
                    .header(HttpHeaders.AUTHORIZATION, obtenerBearerActual())
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ignored) {
            // Si falla la liberación manual, el scheduler de 8083 la libera automáticamente al expirar
        }
    }

    public void reponerStock(String productoId, String talla, String color, int cantidad, String motivo) {
        String colorNormalizado = (color == null || color.isBlank()) ? "UNICO" : color.trim().toUpperCase();
        String tallaNormalizada = talla.trim().toUpperCase();

        try {
            InventarioItemRespuesta[] variantes = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/api/v1/inventario")
                            .queryParam("productoId", productoId)
                            .queryParam("talla", tallaNormalizada)
                            .queryParam("color", colorNormalizado)
                            .build())
                    .retrieve()
                    .body(InventarioItemRespuesta[].class);

            if (variantes == null || variantes.length == 0) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No se encontró variante en inventario para reponer: " + productoId + " (" + tallaNormalizada + "/" + colorNormalizado + ")"
                );
            }

            Long inventarioId = variantes[0].id();

            restClient.patch()
                    .uri("/api/v1/inventario/{id}/stock", inventarioId)
                    .header(HttpHeaders.AUTHORIZATION, obtenerBearerActual())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "tipo", "DEVOLUCION",
                            "cantidad", cantidad,
                            "motivo", motivo
                    ))
                    .retrieve()
                    .toBodilessEntity();

        } catch (HttpClientErrorException e) {
            throw traducirErrorHttp(e);
        } catch (ResourceAccessException e) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "No se pudo conectar con el microservicio de inventario para reponer el stock."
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
        String mensaje = "Error de inventario (" + status.value() + ")";
        try {
            JsonNode root = objectMapper.readTree(e.getResponseBodyAsString());
            if (root.has("message")) {
                mensaje = root.get("message").asText();
            }
        } catch (Exception ignored) {}
        return new ResponseStatusException(status, mensaje);
    }
}