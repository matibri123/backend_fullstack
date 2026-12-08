package com.modaexpress.pagos.dto;

import com.modaexpress.pagos.model.MetodoPago;
import com.modaexpress.pagos.model.TarjetaGuardada;

public record TarjetaGuardadaResponse(
        Long id,
        MetodoPago tipoTarjeta,
        String marca,
        String titular,
        String ultimosDigitos,
        String fechaExpiracion
) {
    public static TarjetaGuardadaResponse fromEntity(TarjetaGuardada t) {
        return new TarjetaGuardadaResponse(
                t.getId(),
                t.getTipoTarjeta(),
                t.getMarca(),
                t.getTitular(),
                t.getUltimosDigitos(),
                t.getFechaExpiracion()
        );
    }
}