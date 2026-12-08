package com.modaexpress.cupones.service;
import com.modaexpress.cupones.dto.*;
import com.modaexpress.cupones.model.*;
import com.modaexpress.cupones.repository.CuponRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@Service
public class CuponService {
    private final CuponRepository cuponRepository;
    public CuponService(CuponRepository cuponRepository) { this.cuponRepository = cuponRepository; }

    @Transactional(readOnly = true)
    public List<Cupon> listarTodos() { return cuponRepository.findAll(); }

    @Transactional(readOnly = true)
    public List<Cupon> listarVigentes() {
        LocalDate hoy = LocalDate.now();
        return cuponRepository.findAll().stream()
                .filter(c -> Boolean.TRUE.equals(c.getActivo()))
                .filter(c -> !c.getFechaExpiracion().isBefore(hoy))
                .filter(c -> c.getUsosActuales() < c.getUsosMaximos())
                .toList();
    }

    @Transactional
    public Cupon crear(Cupon nuevo) {
        String codigoLimpio = nuevo.getCodigo().trim().toUpperCase(Locale.ROOT);
        if (cuponRepository.existsByCodigoIgnoreCase(codigoLimpio)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un cupon con el codigo: " + codigoLimpio);
        }
        if (nuevo.getTipoDescuento() == TipoDescuento.PORCENTAJE && nuevo.getValor() > 90) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El porcentaje no puede superar el 90%");
        }
        nuevo.setCodigo(codigoLimpio);
        nuevo.setUsosActuales(0);
        if (nuevo.getMontoMinimo() == null) nuevo.setMontoMinimo(0);
        if (nuevo.getUsosMaximos() == null) nuevo.setUsosMaximos(100);
        if (nuevo.getActivo() == null) nuevo.setActivo(true);
        return cuponRepository.save(nuevo);
    }

    @Transactional
    public Cupon cambiarEstado(Long id, boolean activo) {
        Cupon cupon = cuponRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cupon no encontrado"));
        cupon.setActivo(activo);
        return cuponRepository.save(cupon);
    }

    @Transactional
    public void eliminar(Long id) {
        if (!cuponRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Cupon no encontrado");
        }
        cuponRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public ValidarCuponResponse validar(ValidarCuponRequest request) {
        Cupon cupon = obtenerYValidarElegibilidad(request.codigo(), request.subtotal());
        int descuento = calcularDescuento(cupon, request.subtotal());
        return new ValidarCuponResponse(true, cupon.getCodigo(), cupon.getDescripcion(),
                cupon.getTipoDescuento().name(), cupon.getValor(), request.subtotal(),
                descuento, Math.max(0, request.subtotal() - descuento), "Cupon aplicado correctamente");
    }

    @Transactional
    public ValidarCuponResponse canjear(ValidarCuponRequest request) {
        Cupon cupon = obtenerYValidarElegibilidad(request.codigo(), request.subtotal());
        int descuento = calcularDescuento(cupon, request.subtotal());
        cupon.setUsosActuales(cupon.getUsosActuales() + 1);
        cuponRepository.save(cupon);
        return new ValidarCuponResponse(true, cupon.getCodigo(), cupon.getDescripcion(),
                cupon.getTipoDescuento().name(), cupon.getValor(), request.subtotal(),
                descuento, Math.max(0, request.subtotal() - descuento), "Cupon canjeado con exito");
    }

    private Cupon obtenerYValidarElegibilidad(String codigo, int subtotal) {
        Cupon cupon = cuponRepository.findByCodigoIgnoreCase(codigo.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El codigo de cupon no existe"));
        if (!Boolean.TRUE.equals(cupon.getActivo())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cupon desactivado");
        if (cupon.getFechaExpiracion().isBefore(LocalDate.now())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cupon expirado");
        if (cupon.getUsosActuales() >= cupon.getUsosMaximos()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Cupon sin usos disponibles");
        if (subtotal < cupon.getMontoMinimo()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Monto minimo requerido: $" + cupon.getMontoMinimo());
        return cupon;
    }

    private int calcularDescuento(Cupon cupon, int subtotal) {
        if (cupon.getTipoDescuento() == TipoDescuento.PORCENTAJE) {
            return (int) Math.round(subtotal * (cupon.getValor() / 100.0));
        }
        return Math.min(subtotal, cupon.getValor());
    }
}