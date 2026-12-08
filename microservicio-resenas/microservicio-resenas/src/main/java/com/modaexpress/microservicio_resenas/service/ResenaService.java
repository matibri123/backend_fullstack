package com.modaexpress.resenas.service;

import com.modaexpress.resenas.dto.*;
import com.modaexpress.resenas.integration.VentasClientHttp;
import com.modaexpress.resenas.model.CalceTalla;
import com.modaexpress.resenas.model.Resena;
import com.modaexpress.resenas.repository.ResenaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ResenaService {

    private final ResenaRepository resenaRepository;
    private final VentasClientHttp ventasClientHttp;

    public ResenaService(ResenaRepository resenaRepository, VentasClientHttp ventasClientHttp) {
        this.resenaRepository = resenaRepository;
        this.ventasClientHttp = ventasClientHttp;
    }

    @Transactional(readOnly = true)
    public ResumenProductoResenasResponse obtenerPorProducto(String productoId) {
        String prodNorm = productoId.trim();
        List<Resena> visibles = resenaRepository.findByProductoIdIgnoreCaseAndVisibleTrueOrderByFechaCreacionDesc(prodNorm);

        long total = visibles.size();
        double promedio = total == 0
                ? 0.0
                : Math.round(visibles.stream().mapToInt(Resena::getCalificacion).average().orElse(0.0) * 10.0) / 10.0;

        long pequeno = visibles.stream().filter(r -> r.getCalce() == CalceTalla.PEQUENO).count();
        long justo = visibles.stream().filter(r -> r.getCalce() == CalceTalla.JUSTO).count();
        long grande = visibles.stream().filter(r -> r.getCalce() == CalceTalla.GRANDE).count();

        return new ResumenProductoResenasResponse(prodNorm, total, promedio, pequeno, justo, grande, visibles);
    }

    @Transactional
    public Resena crear(CrearResenaRequest req, String correoUsuario, String authHeader) {
        String prodId = req.productoId().trim();

        if (resenaRepository.existsByBoletaIdAndProductoIdIgnoreCaseAndUsuarioCorreoIgnoreCase(req.boletaId(), prodId, correoUsuario)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya registraste una reseña para este producto en la boleta #" + req.boletaId());
        }

        BoletaExternaDto boleta = ventasClientHttp.obtenerBoleta(req.boletaId(), authHeader);

        if (boleta == null || boleta.usuarioCorreo() == null || !boleta.usuarioCorreo().equalsIgnoreCase(correoUsuario)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "La boleta #" + req.boletaId() + " no pertenece a tu cuenta.");
        }

        if (!"PAGADA".equalsIgnoreCase(boleta.estado()) && !"ENTREGADA".equalsIgnoreCase(boleta.estado())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Solo puedes reseñar compras pagadas o entregadas.");
        }

        DetalleBoletaExternoDto itemComprado = boleta.detalles() == null ? null : boleta.detalles().stream()
                .filter(d -> d.productoId() != null && d.productoId().equalsIgnoreCase(prodId))
                .findFirst()
                .orElse(null);

        if (itemComprado == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El producto " + prodId + " no forma parte de la boleta #" + req.boletaId());
        }

        Resena resena = new Resena();
        resena.setProductoId(prodId.toUpperCase());
        resena.setBoletaId(req.boletaId());
        resena.setUsuarioCorreo(correoUsuario);
        resena.setUsuarioNombre(boleta.usuarioNombre() != null && !boleta.usuarioNombre().isBlank() ? boleta.usuarioNombre() : correoUsuario);
        resena.setCalificacion(req.calificacion());
        resena.setTallaComprada(
                req.tallaComprada() != null && !req.tallaComprada().isBlank()
                        ? req.tallaComprada().trim().toUpperCase()
                        : itemComprado.talla()
        );
        resena.setCalce(parsearCalce(req.calce()));
        resena.setComentario(req.comentario().trim());
        resena.setVisible(true);
        resena.setFechaCreacion(LocalDateTime.now());

        return resenaRepository.save(resena);
    }

    @Transactional(readOnly = true)
    public List<Resena> listarMisResenas(String correoUsuario) {
        return resenaRepository.findByUsuarioCorreoIgnoreCaseOrderByFechaCreacionDesc(correoUsuario);
    }

    @Transactional(readOnly = true)
    public List<Resena> listarTodas() {
        return resenaRepository.findAllByOrderByFechaCreacionDesc();
    }

    @Transactional
    public Resena cambiarVisibilidad(Long id, boolean visible) {
        Resena resena = resenaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reseña no encontrada."));
        resena.setVisible(visible);
        return resenaRepository.save(resena);
    }

    private CalceTalla parsearCalce(String calceTxt) {
        if (calceTxt == null || calceTxt.isBlank()) return CalceTalla.JUSTO;
        try {
            return CalceTalla.valueOf(calceTxt.trim().toUpperCase());
        } catch (Exception e) {
            return CalceTalla.JUSTO;
        }
    }
}