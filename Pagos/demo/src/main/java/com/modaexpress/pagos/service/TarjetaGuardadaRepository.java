package com.modaexpress.pagos.repository;

import com.modaexpress.pagos.model.MetodoPago;
import com.modaexpress.pagos.model.TarjetaGuardada;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TarjetaGuardadaRepository extends JpaRepository<TarjetaGuardada, Long> {

    List<TarjetaGuardada> findByUsuarioCorreoIgnoreCaseOrderByFechaCreacionDesc(String usuarioCorreo);

    Optional<TarjetaGuardada> findByIdAndUsuarioCorreoIgnoreCase(Long id, String usuarioCorreo);

    Optional<TarjetaGuardada> findFirstByUsuarioCorreoIgnoreCaseAndTipoTarjetaAndUltimosDigitosAndFechaExpiracion(
            String usuarioCorreo, MetodoPago tipoTarjeta, String ultimosDigitos, String fechaExpiracion);
}