package com.modaexpress.resenas.repository;

import com.modaexpress.resenas.model.Resena;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ResenaRepository extends JpaRepository<Resena, Long> {
    List<Resena> findByProductoIdIgnoreCaseAndVisibleTrueOrderByFechaCreacionDesc(String productoId);
    List<Resena> findByUsuarioCorreoIgnoreCaseOrderByFechaCreacionDesc(String usuarioCorreo);
    List<Resena> findAllByOrderByFechaCreacionDesc();
    boolean existsByBoletaIdAndProductoIdIgnoreCaseAndUsuarioCorreoIgnoreCase(Long boletaId, String productoId, String usuarioCorreo);
}