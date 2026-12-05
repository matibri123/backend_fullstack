package com.modaexpress.inventario;

import com.modaexpress.inventario.dto.*;
import com.modaexpress.inventario.model.EstadoReserva;
import com.modaexpress.inventario.service.InventarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class InventarioServiceTest {

    @Autowired
    private InventarioService inventarioService;

    @Test
    void flujoCompletoReservaYConfirmacion() {
        InventarioResponse creada = inventarioService.registrarVariante(
                new InventarioRequest("TEST-01", "M", "AZUL", 10, 3), "admin@modaexpress.cl");

        assertEquals(10, creada.stockDisponible());

        ReservaResponse reserva = inventarioService.reservar(
                new ReservaRequest("BOL-100", List.of(new DetalleReservaRequest("TEST-01", "M", "AZUL", 4))),
                "cliente@modaexpress.cl"
        );

        assertEquals(EstadoReserva.ACTIVA, reserva.estado());

        InventarioResponse trasReserva = inventarioService.listarPorProducto("TEST-01").get(0);
        assertEquals(6, trasReserva.stockDisponible());
        assertEquals(4, trasReserva.stockReservado());

        ReservaResponse confirmada = inventarioService.confirmarReserva(reserva.id(), "cliente@modaexpress.cl");
        assertEquals(EstadoReserva.CONFIRMADA, confirmada.estado());

        InventarioResponse trasConfirmacion = inventarioService.listarPorProducto("TEST-01").get(0);
        assertEquals(6, trasConfirmacion.stockDisponible());
        assertEquals(0, trasConfirmacion.stockReservado());
    }

    @Test
    void rechazaReservaCuandoNoHayStockSuficiente() {
        inventarioService.registrarVariante(
                new InventarioRequest("TEST-02", "L", "ROJO", 2, 1), "admin@modaexpress.cl");

        ReservaRequest req = new ReservaRequest(
                "BOL-101", List.of(new DetalleReservaRequest("TEST-02", "L", "ROJO", 5)));

        assertThrows(IllegalStateException.class,
                () -> inventarioService.reservar(req, "cliente@modaexpress.cl"));
    }
}