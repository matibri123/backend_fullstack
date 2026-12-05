package com.modaexpress.pagos.dto;

import java.util.Map;

public record ResumenPagosResponse(
        long totalTransacciones,
        long cantidadAprobados,
        long cantidadRechazados,
        long cantidadReembolsados,
        long totalRecaudado,
        long totalReembolsado,
        long ingresoNeto,
        Map<String, Long> porMetodoPago
) {}