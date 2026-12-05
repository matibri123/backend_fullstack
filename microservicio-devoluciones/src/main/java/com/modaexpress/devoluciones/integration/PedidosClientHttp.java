package com.modaexpress.devoluciones.integration;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.modaexpress.devoluciones.exception.RecursoNoEncontradoException;
import com.modaexpress.devoluciones.exception.ServicioExternoNoDisponibleException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.math.BigDecimal;
import java.util.List;

@Component
@Primary
public class PedidosClientHttp implements PedidosClient {

    private static final Logger log = LoggerFactory.getLogger(PedidosClientHttp.class);
    private final RestClient restClient;

    public PedidosClientHttp(
            @Value("${gateway.service.url:http://localhost:8080}") String gatewayUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(gatewayUrl)
                .build();
    }

    @Override
    public CompraVerificada consultarCompra(Long pedidoId) {
        String authHeader = obtenerAuthorizationHeaderActual();

        try {
            BoletaExternaResponse boleta = restClient.get()
                    .uri("/gw/ventas/{pedidoId}", pedidoId)
                    .headers(headers -> {
                        if (authHeader != null && !authHeader.isBlank()) {
                            headers.set(HttpHeaders.AUTHORIZATION, authHeader);
                        }
                    })
                    .retrieve()
                    .body(BoletaExternaResponse.class);

            if (boleta == null || boleta.id() == null) {
                throw new RecursoNoEncontradoException("Compra no encontrada: " + pedidoId);
            }

            return mapearACompraVerificada(boleta);

        } catch (HttpClientErrorException.NotFound ex) {
            log.warn("Boleta {} no encontrada en /gw/ventas", pedidoId);
            throw new RecursoNoEncontradoException("Compra no encontrada: " + pedidoId);

        } catch (HttpClientErrorException ex) {
            log.warn("Error HTTP al consultar boleta {} en /gw/ventas: {}", pedidoId, ex.getStatusCode());
            throw new ServicioExternoNoDisponibleException("Error al verificar la compra en ventas");

        } catch (RecursoNoEncontradoException ex) {
            throw ex;

        } catch (Exception ex) {
            log.error("Error de comunicacion con Gateway (8080) al consultar boleta {}: {}", pedidoId, ex.getMessage(), ex);
            throw new ServicioExternoNoDisponibleException("El servicio de ventas no se encuentra disponible");
        }
    }

    private CompraVerificada mapearACompraVerificada(BoletaExternaResponse boleta) {
        String estado = boleta.estado() != null ? boleta.estado().trim().toUpperCase() : "";
        boolean pagada = "PAGADA".equals(estado) || "ENTREGADA".equals(estado);
        boolean entregada = "ENTREGADA".equals(estado);

        BigDecimal montoPagado = boleta.total() != null
                ? boleta.total()
                : (boleta.subtotal() != null ? boleta.subtotal() : BigDecimal.ZERO);

        List<ProductoCompraVerificado> productos = boleta.detalles() == null
                ? List.of()
                : boleta.detalles().stream()
                        .map(det -> new ProductoCompraVerificado(
                                det.id(),
                                det.productoId(),
                                det.productoNombre(),
                                det.talla() != null && !det.talla().isBlank() ? det.talla() : "UNICO",
                                det.cantidad(),
                                det.precioUnitario()
                        ))
                        .toList();

        return new CompraVerificada(
                boleta.id(),
                boleta.usuarioCorreo(),
                boleta.pagoId() != null ? boleta.pagoId() : boleta.id(),
                pagada,
                entregada,
                null,
                montoPagado,
                "CLP",
                productos
        );
    }

    private String obtenerAuthorizationHeaderActual() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            HttpServletRequest request = attrs.getRequest();
            return request.getHeader(HttpHeaders.AUTHORIZATION);
        }
        return null;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record BoletaExternaResponse(
            Long id,
            String usuarioCorreo,
            Long pagoId,
            String estado,
            BigDecimal subtotal,
            BigDecimal envio,
            BigDecimal total,
            List<DetalleBoletaExternaResponse> detalles
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record DetalleBoletaExternaResponse(
            Long id,
            String productoId,
            String productoNombre,
            String talla,
            String color,
            Integer cantidad,
            BigDecimal precioUnitario,
            BigDecimal subtotal
    ) {
    }
}