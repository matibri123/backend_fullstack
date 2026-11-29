package com.backend.backend.service;

import com.backend.backend.dto.BoletaRequest;
import com.backend.backend.dto.BoletaResponse;
import com.backend.backend.dto.DetalleBoletaRequest;
import com.backend.backend.model.Boleta;
import com.backend.backend.model.Categoria;
import com.backend.backend.model.DetalleBoleta;
import com.backend.backend.model.EstadoBoleta;
import com.backend.backend.model.Producto;
import com.backend.backend.model.Rol;
import com.backend.backend.model.Usuario;
import com.backend.backend.repository.BoletaRepository;
import com.backend.backend.repository.ProductoRepository;
import com.backend.backend.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BoletaServiceTest {

    @Mock
    private BoletaRepository boletaRepository;

    @Mock
    private ProductoRepository productoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private BoletaService boletaService;

    private Usuario cliente;
    private Producto polera;

    @BeforeEach
    void setUp() {
        cliente = new Usuario("Cliente Test", "cliente@modaexpress.cl", "hash", Rol.CLIENTE);
        cliente.setId(1L);

        Categoria hombre = new Categoria("HOMBRE");
        hombre.setId(1L);

        polera = new Producto("PR001", "Polera básica", hombre, "/img/Polera.jpg", 12000, 10, "Desc");
    }

    @Test
    void crearBoletaCalculaTotalesEnServidorYDescuentaStock() {
        BoletaRequest request = new BoletaRequest(
                List.of(new DetalleBoletaRequest("PR001", "m", 2))
        );

        when(usuarioRepository.findByCorreo("cliente@modaexpress.cl")).thenReturn(Optional.of(cliente));
        when(productoRepository.findById("PR001")).thenReturn(Optional.of(polera));
        when(boletaRepository.save(any(Boleta.class))).thenAnswer(inv -> {
            Boleta b = inv.getArgument(0);
            b.setId(100L);
            return b;
        });

        BoletaResponse response = boletaService.crear(request, "cliente@modaexpress.cl");

        assertEquals(8, polera.getStock());
        assertEquals(24000, response.subtotal());
        assertEquals(3500, response.envio());
        assertEquals(27500, response.total());
        assertEquals("PAGADA", response.estado());
    }

    @Test
    void crearBoletaConStockInsuficienteLanzaConflict() {
        BoletaRequest request = new BoletaRequest(
                List.of(new DetalleBoletaRequest("PR001", "L", 50))
        );

        when(usuarioRepository.findByCorreo("cliente@modaexpress.cl")).thenReturn(Optional.of(cliente));
        when(productoRepository.findById("PR001")).thenReturn(Optional.of(polera));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> boletaService.crear(request, "cliente@modaexpress.cl")
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertEquals(10, polera.getStock());
        verify(boletaRepository, never()).save(any());
    }

    @Test
    void cancelarBoletaReponeStockUnaSolaVez() {
        Boleta boleta = new Boleta();
        boleta.setId(50L);
        boleta.setUsuario(cliente);
        boleta.setEstado(EstadoBoleta.PAGADA);

        DetalleBoleta detalle = new DetalleBoleta();
        detalle.setProducto(polera);
        detalle.setCantidad(3);
        detalle.setPrecioUnitario(12000);
        detalle.setSubtotal(36000);
        detalle.setTalla("M");
        boleta.agregarDetalle(detalle);

        when(boletaRepository.findById(50L)).thenReturn(Optional.of(boleta));
        when(boletaRepository.save(any(Boleta.class))).thenAnswer(inv -> inv.getArgument(0));

        boletaService.cambiarEstado(50L, EstadoBoleta.CANCELADA);
        assertEquals(13, polera.getStock());

        // Segunda llamada con CANCELADA no debe volver a sumar stock
        boletaService.cambiarEstado(50L, EstadoBoleta.CANCELADA);
        assertEquals(13, polera.getStock());
    }

    @Test
    void clienteNoPuedeConsultarBoletaDeOtroUsuario() {
        Usuario otroCliente = new Usuario("Otro", "otro@modaexpress.cl", "hash", Rol.CLIENTE);
        otroCliente.setId(2L);

        Boleta boletaAjena = new Boleta();
        boletaAjena.setId(77L);
        boletaAjena.setUsuario(otroCliente);
        boletaAjena.setEstado(EstadoBoleta.PAGADA);

        when(boletaRepository.findById(77L)).thenReturn(Optional.of(boletaAjena));
        when(usuarioRepository.findByCorreo("cliente@modaexpress.cl")).thenReturn(Optional.of(cliente));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> boletaService.buscarPorId(77L, "cliente@modaexpress.cl")
        );

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }
}