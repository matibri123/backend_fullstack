package com.backend.backend.service;

import com.backend.backend.model.Producto;
import com.backend.backend.repository.ProductoRepository;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProductoService {

    private final ProductoRepository repository;

    public ProductoService(ProductoRepository repository) {
        this.repository = repository;
    }

    // Listar productos
    public List<Producto> listar() {
        return repository.findAll();
    }

    // Buscar producto por ID
    public Producto buscarPorId(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Producto no encontrado: " + id
                ));
    }

    // Crear producto
    @Transactional
    public Producto crear(Producto producto) {

        if (repository.existsById(producto.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El producto ya existe"
            );
        }

        return repository.save(producto);
    }

    // Actualizar producto
    @Transactional
    public Producto actualizar(String id, Producto datos) {

        Producto producto = buscarPorId(id);

        producto.setNombre(datos.getNombre());
        producto.setCategoria(datos.getCategoria());
        producto.setImagen(datos.getImagen());
        producto.setPrecio(datos.getPrecio());
        producto.setStock(datos.getStock());
        producto.setDescripcion(datos.getDescripcion());

        return repository.save(producto);
    }

    // Eliminar producto
    @Transactional
    public void eliminar(String id) {

        Producto producto = buscarPorId(id);

        repository.delete(producto);
    }
}