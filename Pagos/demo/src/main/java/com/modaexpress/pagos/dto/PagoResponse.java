package com.modaexpress.pagos.dto;

import com.modaexpress.pagos.model.EstadoPago;
import com.modaexpress.pagos.model.MetodoPago;
import com.modaexpress.pagos.model.Pago;
import java.time.LocalDateTime;

public record PagoResponse(
        Long id,
        String codigoTransaccion,
        Long boletaId,
        String referenciaOrden,
        String usuarioCorreo,
        Integer monto,
        MetodoPago metodoPago,
        String ultimosDigitos,
        EstadoPago estado,
        String mensajeGateway,
        String motivoReembolso,
        LocalDateTime fechaCreacion,
        LocalDateTime fechaActualizacion
) {
    public static PagoResponse fromEntity(Pago p) {
        return new PagoResponse(
                p.getId(),
                p.getCodigoTransaccion(),
                p.getBoletaId(),
                p.getReferenciaOrden(),
                p.getUsuarioCorreo(),
                p.getMonto(),
                p.getMetodoPago(),
                p.getUltimosDigitos(),
                p.getEstado(),
                p.getMensajeGateway(),
                p.getMotivoReembolso(),
                p.getFechaCreacion(),
                p.getFechaActualizacion()
        );
    }
}