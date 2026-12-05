package com.modaexpress.devoluciones.exception;

public class ConflictoDevolucionException extends RuntimeException {

    public ConflictoDevolucionException(String mensaje) {
        super(mensaje);
    }

    public ConflictoDevolucionException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
