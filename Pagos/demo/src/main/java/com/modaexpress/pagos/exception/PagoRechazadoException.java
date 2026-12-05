package com.modaexpress.pagos.exception;

import com.modaexpress.pagos.dto.PagoResponse;

public class PagoRechazadoException extends RuntimeException {

    private final PagoResponse pago;

    public PagoRechazadoException(String message, PagoResponse pago) {
        super(message);
        this.pago = pago;
    }

    public PagoResponse getPago() {
        return pago;
    }
}