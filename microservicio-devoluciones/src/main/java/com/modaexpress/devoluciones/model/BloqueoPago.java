package com.modaexpress.devoluciones.model;

import jakarta.persistence.*;

@Entity
@Table(name = "bloqueos_pago")
public class BloqueoPago {

    @Id
    @Column(name = "pago_id", nullable = false)
    private Long pagoId;

    public BloqueoPago() {
    }

    public BloqueoPago(Long pagoId) {
        this.pagoId = pagoId;
    }

    public Long getPagoId() {
        return pagoId;
    }
}
