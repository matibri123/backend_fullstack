package com.modaexpress.soporte.repository;

import com.modaexpress.soporte.model.TicketSoporte;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TicketSoporteRepository extends JpaRepository<TicketSoporte, Long> {
    List<TicketSoporte> findAllByOrderByFechaCreacionDesc();
    List<TicketSoporte> findByUsuarioEmailOrderByFechaCreacionDesc(String usuarioEmail);
}
