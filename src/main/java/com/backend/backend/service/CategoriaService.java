package com.backend.backend.service;

import com.backend.backend.dto.CategoriaRequest;
import com.backend.backend.dto.CategoriaResponse;
import com.backend.backend.model.Categoria;
import com.backend.backend.repository.CategoriaRepository;
import com.backend.backend.repository.ProductoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@Service
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;

    public CategoriaService(
            CategoriaRepository categoriaRepository,
            ProductoRepository productoRepository) {
        this.categoriaRepository = categoriaRepository;
        this.productoRepository = productoRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoriaResponse> listar() {
        return categoriaRepository.findAll()
                .stream()
                .map(CategoriaResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public CategoriaResponse buscarPorId(Long id) {
        Categoria categoria = obtenerEntidadPorId(id);
        return CategoriaResponse.fromEntity(categoria);
    }

    @Transactional
    public CategoriaResponse crear(CategoriaRequest request) {
        String nombreNormalizado = request.nombre().trim().toUpperCase(Locale.ROOT);

        if (categoriaRepository.existsByNombreIgnoreCase(nombreNormalizado)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe una categoría con el nombre: " + nombreNormalizado
            );
        }

        Categoria categoria = new Categoria(nombreNormalizado);
        Categoria guardada = categoriaRepository.save(categoria);
        return CategoriaResponse.fromEntity(guardada);
    }

    @Transactional
    public CategoriaResponse actualizar(Long id, CategoriaRequest request) {
        Categoria categoria = obtenerEntidadPorId(id);
        String nombreNormalizado = request.nombre().trim().toUpperCase(Locale.ROOT);

        categoriaRepository.findByNombreIgnoreCase(nombreNormalizado)
                .ifPresent(existente -> {
                    if (!existente.getId().equals(id)) {
                        throw new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Ya existe otra categoría con el nombre: " + nombreNormalizado
                        );
                    }
                });

        categoria.setNombre(nombreNormalizado);
        Categoria actualizada = categoriaRepository.save(categoria);
        return CategoriaResponse.fromEntity(actualizada);
    }

    @Transactional
    public void eliminar(Long id) {
        Categoria categoria = obtenerEntidadPorId(id);

        if (productoRepository.existsByCategoriaId(id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede eliminar la categoría porque tiene productos asociados"
            );
        }

        categoriaRepository.delete(categoria);
    }

    public Categoria obtenerEntidadPorId(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Categoría no encontrada con ID: " + id
                ));
    }
}