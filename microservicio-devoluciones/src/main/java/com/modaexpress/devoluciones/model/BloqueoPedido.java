package com.modaexpress.devoluciones.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "bloqueos_pedido")
public class BloqueoPedido {

    @Id
    @Column(name = "pedido_id", nullable = false)
    private Long pedidoId;

    public BloqueoPedido() {
    }

    public BloqueoPedido(Long pedidoId) {
        this.pedidoId = pedidoId;
    }

    public Long getPedidoId() {
        return pedidoId;
    }

    public void setPedidoId(Long pedidoId) {
        this.pedidoId = pedidoId;
    }
}