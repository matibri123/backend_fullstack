package com.backend.backend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

public record BoletaRequest(

    @NotEmpty(message = "La boleta debe contener al menos un producto")
    @Valid
    List<DetalleBoletaRequest> items,

    String metodoPago,

    @Size(max = 4, message = "Solo se permiten los últimos 4 dígitos")
    String ultimosDigitos,

    @Size(max = 4, message = "El CVV no puede superar los 4 dígitos")
    String cvv,

    Boolean forzarRechazo

) {
    public BoletaRequest(List<DetalleBoletaRequest> items) {
        this(items, "WEBPAY", null, null, false);
    }

    public BoletaRequest(List<DetalleBoletaRequest> items, String metodoPago, String ultimosDigitos, Boolean forzarRechazo) {
        this(items, metodoPago, ultimosDigitos, null, forzarRechazo);
    }
}