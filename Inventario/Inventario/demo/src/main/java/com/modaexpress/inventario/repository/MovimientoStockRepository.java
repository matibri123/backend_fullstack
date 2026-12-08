// MovimientoStockRepository.java
package com.modaexpress.inventario.repository;

import com.modaexpress.inventario.model.MovimientoStock;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MovimientoStockRepository extends JpaRepository<MovimientoStock, Long> {
    List<MovimientoStock> findAllByOrderByFechaDesc();
    List<MovimientoStock> findByInventarioIdOrderByFechaDesc(Long inventarioId);
}