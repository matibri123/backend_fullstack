package com.backend.backend.service;

import com.backend.backend.dto.ProductoRequest;
import com.backend.backend.dto.ProductoResponse;
import com.backend.backend.dto.ProductoUpdateRequest;
import com.backend.backend.model.Categoria;
import com.backend.backend.model.Producto;
import com.backend.backend.repository.DetalleBoletaRepository;
import com.backend.backend.repository.ProductoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@Service
public class ProductoService {

    private final ProductoRepository productoRepository;
    private final CategoriaService categoriaService;
    private final DetalleBoletaRepository detalleBoletaRepository;

    public ProductoService(
            ProductoRepository productoRepository,
            CategoriaService categoriaService,
            DetalleBoletaRepository detalleBoletaRepository) {
        this.productoRepository = productoRepository;
        this.categoriaService = categoriaService;
        this.detalleBoletaRepository = detalleBoletaRepository;
    }

    @Transactional(readOnly = true)
    public List<ProductoResponse> listar(Long categoriaId) {
        List<Producto> productos = (categoriaId != null)
                ? productoRepository.findByCategoriaId(categoriaId)
                : productoRepository.findAll();

        return productos.stream()
                .map(ProductoResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductoResponse buscarPorId(String id) {
        Producto producto = obtenerEntidadPorId(id);
        return ProductoResponse.fromEntity(producto);
    }

    @Transactional
    public ProductoResponse crear(ProductoRequest request) {
        String codigoNormalizado = request.id().trim().toUpperCase(Locale.ROOT);

        if (productoRepository.existsById(codigoNormalizado)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe un producto con el código: " + codigoNormalizado
            );
        }

        Categoria categoria = categoriaService.obtenerEntidadPorId(request.categoriaId());

        Producto producto = new Producto(
                codigoNormalizado,
                request.nombre().trim(),
                categoria,
                request.imagen().trim(),
                request.precio(),
                request.stock(),
                request.descripcion() != null ? request.descripcion().trim() : null
        );

        Producto guardado = productoRepository.save(producto);
        return ProductoResponse.fromEntity(guardado);
    }

    @Transactional
    public ProductoResponse actualizar(String id, ProductoUpdateRequest request) {
        Producto producto = obtenerEntidadPorId(id);
        Categoria categoria = categoriaService.obtenerEntidadPorId(request.categoriaId());

        producto.setNombre(request.nombre().trim());
        producto.setCategoria(categoria);
        producto.setImagen(request.imagen().trim());
        producto.setPrecio(request.precio());
        producto.setStock(request.stock());
        producto.setDescripcion(request.descripcion() != null ? request.descripcion().trim() : null);

        Producto actualizado = productoRepository.save(producto);
        return ProductoResponse.fromEntity(actualizado);
    }

    @Transactional
    public void eliminar(String id) {
        Producto producto = obtenerEntidadPorId(id);

        if (detalleBoletaRepository.existsByProductoId(producto.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede eliminar el producto porque tiene ventas registradas en boletas"
            );
        }

        productoRepository.delete(producto);
    }

    public Producto obtenerEntidadPorId(String id) {
        return productoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Producto no encontrado: " + id
                ));
    }
}