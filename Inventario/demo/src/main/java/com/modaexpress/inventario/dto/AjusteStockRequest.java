// AjusteStockRequest.java
package com.modaexpress.inventario.dto;

import com.modaexpress.inventario.model.TipoMovimiento;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record AjusteStockRequest(
        @NotNull(message = "El tipo de movimiento es obligatorio") TipoMovimiento tipo,
        @NotNull(message = "La cantidad es obligatoria")
        @PositiveOrZero(message = "La cantidad debe ser mayor o igual a 0") Integer cantidad,
        String motivo
) {}