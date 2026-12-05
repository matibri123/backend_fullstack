package com.modaexpress.devoluciones.exception;

public class ValidacionCompraException extends RuntimeException {

    public ValidacionCompraException(String mensaje) {
        super(mensaje);
    }

    public ValidacionCompraException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
