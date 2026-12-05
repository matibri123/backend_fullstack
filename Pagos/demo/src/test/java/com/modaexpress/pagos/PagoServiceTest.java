package com.modaexpress.pagos;

import com.modaexpress.pagos.dto.PagoRequest;
import com.modaexpress.pagos.dto.PagoResponse;
import com.modaexpress.pagos.exception.PagoRechazadoException;
import com.modaexpress.pagos.model.EstadoPago;
import com.modaexpress.pagos.model.MetodoPago;
import com.modaexpress.pagos.service.PagoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class PagoServiceTest {

    @Autowired
    private PagoService pagoService;

    @Test
    void procesarYReembolsarPagoExitosa() {
        PagoResponse aprobado = pagoService.procesarPago(
                new PagoRequest(10L, "ORD-001", 28500, MetodoPago.WEBPAY, "4242", false),
                "cliente@modaexpress.cl"
        );

        assertEquals(EstadoPago.APROBADO, aprobado.estado());
        assertTrue(aprobado.codigoTransaccion().startsWith("TRX-"));

        PagoResponse reembolsado = pagoService.reembolsarPorBoleta(
                10L, "Boleta cancelada", "admin@modaexpress.cl", true
        );

        assertEquals(EstadoPago.REEMBOLSADO, reembolsado.estado());
    }

    @Test
    void rechazaPagoConTarjetaTerminadaEn0000() {
        PagoRequest req = new PagoRequest(11L, "ORD-002", 15000, MetodoPago.TARJETA_CREDITO, "0000", false);

        assertThrows(PagoRechazadoException.class,
                () -> pagoService.procesarPago(req, "cliente@modaexpress.cl"));
    }
}