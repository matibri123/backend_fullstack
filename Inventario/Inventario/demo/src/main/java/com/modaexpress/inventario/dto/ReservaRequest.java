// ReservaRequest.java
package com.modaexpress.inventario.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record ReservaRequest(
        @NotBlank(message = "La referencia de orden es obligatoria") String referenciaOrden,
        @NotEmpty(message = "Debe incluir al menos un ítem a reservar")
        @Valid List<DetalleReservaRequest> items
) {}