package com.modaexpress.envios.repository;

import com.modaexpress.envios.model.Envio;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface EnvioRepository extends JpaRepository<Envio, Long> {
    List<Envio> findByUsuarioCorreoOrderByFechaCreacionDesc(String usuarioCorreo);
    List<Envio> findAllByOrderByFechaCreacionDesc();
    Optional<Envio> findByCodigoSeguimientoIgnoreCase(String codigoSeguimiento);
    Optional<Envio> findByBoletaId(Long boletaId);
}
