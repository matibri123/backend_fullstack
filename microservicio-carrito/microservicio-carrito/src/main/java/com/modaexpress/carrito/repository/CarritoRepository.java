package com.modaexpress.carrito.repository;
import com.modaexpress.carrito.model.Carrito;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface CarritoRepository extends JpaRepository<Carrito, Long> {
    Optional<Carrito> findByUsuarioCorreo(String usuarioCorreo);
}
