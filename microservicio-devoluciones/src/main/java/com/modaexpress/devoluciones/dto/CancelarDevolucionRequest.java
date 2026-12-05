package com.modaexpress.devoluciones.dto;

import jakarta.validation.constraints.*;

public record CancelarDevolucionRequest(

    @NotBlank
    @Size(max = 500)
    String motivo

) {
}
