package com.backend.backend.service;

import com.backend.backend.dto.ProductoRequest;
import com.backend.backend.dto.ProductoResponse;
import com.backend.backend.model.Categoria;
import com.backend.backend.model.Producto;
import com.backend.backend.repository.DetalleBoletaRepository;
import com.backend.backend.repository.ProductoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductoServiceTest {

    @Mock
    private ProductoRepository productoRepository;

    @Mock
    private CategoriaService categoriaService;

    @Mock
    private DetalleBoletaRepository detalleBoletaRepository;

    @InjectMocks
    private ProductoService productoService;

    @Test
    void crearProductoExitosamente() {
        Categoria cat = new Categoria("HOMBRE");
        cat.setId(1L);

        ProductoRequest request = new ProductoRequest(
                "pr005", "Chaqueta Denim", 1L, "/img/Chaqueta.png", 45000, 10, "Chaqueta clásica"
        );

        when(productoRepository.existsById("PR005")).thenReturn(false);
        when(categoriaService.obtenerEntidadPorId(1L)).thenReturn(cat);
        when(productoRepository.save(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));

        ProductoResponse response = productoService.crear(request);

        assertEquals("PR005", response.id());
        assertEquals("HOMBRE", response.categoriaNombre());
        assertEquals(45000, response.precio());
    }

    @Test
    void crearProductoDuplicadoLanzaConflict() {
        ProductoRequest request = new ProductoRequest(
                "PR001", "Polera", 1L, "/img/Polera.jpg", 12000, 10, "Desc"
        );
        when(productoRepository.existsById("PR001")).thenReturn(true);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> productoService.crear(request)
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }
}