// InventarioRepository.java
package com.modaexpress.inventario.repository;

import com.modaexpress.inventario.model.Inventario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface InventarioRepository extends JpaRepository<Inventario, Long> {

    List<Inventario> findByProductoId(String productoId);

    Optional<Inventario> findByProductoIdAndTallaIgnoreCaseAndColorIgnoreCase(
            String productoId, String talla, String color);

    @Query("SELECT i FROM Inventario i WHERE i.stockDisponible <= i.stockMinimo")
    List<Inventario> findStockBajo();
}