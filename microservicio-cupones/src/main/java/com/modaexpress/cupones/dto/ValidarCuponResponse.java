package com.modaexpress.cupones.dto;
public record ValidarCuponResponse(
    boolean valido, String codigo, String descripcion, String tipoDescuento,
    Integer valor, Integer subtotalOriginal, Integer montoDescuento,
    Integer totalConDescuento, String mensaje
) {}