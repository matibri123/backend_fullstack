package com.modaexpress.pagos.repository;

import com.modaexpress.pagos.model.EstadoPago;
import com.modaexpress.pagos.model.Pago;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PagoRepository extends JpaRepository<Pago, Long> {

    List<Pago> findAllByOrderByFechaCreacionDesc();

    List<Pago> findByUsuarioCorreoIgnoreCaseOrderByFechaCreacionDesc(String usuarioCorreo);

    Optional<Pago> findFirstByBoletaIdAndEstadoOrderByFechaCreacionDesc(Long boletaId, EstadoPago estado);

    Optional<Pago> findFirstByBoletaIdOrderByFechaCreacionDesc(Long boletaId);
}