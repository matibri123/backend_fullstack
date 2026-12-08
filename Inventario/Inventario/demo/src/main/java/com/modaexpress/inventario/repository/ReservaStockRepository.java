// ReservaStockRepository.java
package com.modaexpress.inventario.repository;

import com.modaexpress.inventario.model.EstadoReserva;
import com.modaexpress.inventario.model.ReservaStock;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;

public interface ReservaStockRepository extends JpaRepository<ReservaStock, Long> {
    List<ReservaStock> findByEstadoAndFechaExpiracionBefore(EstadoReserva estado, LocalDateTime fecha);
}