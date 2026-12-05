package com.modaexpress.devoluciones.integration;

import com.modaexpress.devoluciones.dto.*;
import com.modaexpress.devoluciones.model.*;
import com.modaexpress.devoluciones.service.*;
import com.modaexpress.devoluciones.exception.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.Authentication;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:flujo_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE"
})
@ActiveProfiles("test")
class FlujoDevolucionIntegrationTest {

    @Autowired
    private DevolucionService devoluciones;

    @Autowired
    private DetalleDevolucionService detalles;

    @Autowired
    private ReembolsoService reembolsos;

    @Autowired
    private ProcesamientoReembolsoService procesamiento;

    @Autowired
    private FinalizacionDevolucionService finalizacion;

    @Autowired
    private ReposicionProductoService reposicion;

    @MockitoBean
    private PedidosClient pedidos;

    @MockitoBean
    private PagosClient pagos;

    @MockitoBean
    private InventarioClient inventario;

    private final Authentication cliente =
        usuario("cliente@prueba.test", "ROLE_CLIENTE");

    private final Authentication administrador =
        usuario("admin@prueba.test", "ROLE_ADMIN");

    @Test
    void flujoCompletoDevolucionYReembolso() {

        BigDecimal monto = new BigDecimal("20000.00");

        when(pedidos.consultarCompra(100L))
            .thenReturn(new CompraVerificada(
                100L,
                "cliente@prueba.test",
                200L,
                true,
                true,
                Instant.now().minusSeconds(86400),
                monto,
                "CLP",
                List.of(new ProductoCompraVerificado(
                    300L,
                    "PR003",
                    "Polera",
                    "M",
                    1,
                    monto
                ))
            ));

        when(pagos.consultarPago(200L))
            .thenReturn(new PagosClient.PagoVerificado(
                200L,
                100L,
                true,
                monto,
                monto,
                "CLP"
            ));

        CrearDevolucionRequest solicitud =
            new CrearDevolucionRequest(
                100L,
                TipoDevolucion.REEMBOLSO_TOTAL,
                MotivoDevolucion.TALLA_INCORRECTA,
                "Solicitud de prueba",
                List.of(new DetalleDevolucionRequest(
                    300L,
                    1,
                    null
                ))
            );

        DevolucionResponse creada =
            devoluciones.crear(solicitud, cliente);

        Long id = creada.id();
        Long detalleId = creada.detalles().get(0).id();

        assertEquals(
            EstadoDevolucion.SOLICITADA,
            creada.estado()
        );

        Authentication otroCliente =
            usuario("otro@prueba.test", "ROLE_CLIENTE");

        assertThrows(
            RecursoNoEncontradoException.class,
            () -> devoluciones.obtener(id, otroCliente)
        );

        devoluciones.revisar(
            id,
            new RevisarDevolucionRequest(
                EstadoDevolucion.EN_REVISION,
                "Revision"
            ),
            administrador
        );

        devoluciones.revisar(
            id,
            new RevisarDevolucionRequest(
                EstadoDevolucion.APROBADA,
                "Aprobada"
            ),
            administrador
        );

        detalles.recibir(
            id,
            detalleId,
            administrador
        );

        detalles.inspeccionar(
            id,
            detalleId,
            new InspeccionarProductoRequest(
                EstadoProductoDevuelto.EN_INSPECCION,
                "Inspeccion"
            ),
            administrador
        );

        detalles.inspeccionar(
            id,
            detalleId,
            new InspeccionarProductoRequest(
                EstadoProductoDevuelto.APTO_REPOSICION,
                "Producto en buen estado"
            ),
            administrador
        );

        when(inventario.reincorporarProducto(
            eq(id),
            eq(detalleId),
            eq("PR003"),
            eq("M"),
            eq(1),
            anyString()
        )).thenReturn(
            new InventarioClient.ResultadoReposicion(
                "INV-PRUEBA",
                InventarioClient.EstadoReposicion.CONFIRMADA
            )
        );

        assertEquals(
            EstadoProductoDevuelto.REINCORPORADO_INVENTARIO,
            reposicion.reincorporar(
                id, detalleId, administrador
            ).estadoProducto()
        );

        reposicion.reincorporar(
            id, detalleId, administrador
        );

        verify(inventario, times(1))
            .reincorporarProducto(
                anyLong(),
                anyLong(),
                anyString(),
                anyString(),
                anyInt(),
                anyString()
            );

        ReembolsoResponse autorizado =
            reembolsos.autorizar(id, administrador);

        assertEquals(
            EstadoReembolso.PENDIENTE,
            autorizado.estado()
        );

        assertThrows(
            ConflictoDevolucionException.class,
            () -> finalizacion.finalizar(
                id, administrador
            )
        );

        when(pagos.ejecutarReembolso(
            eq(200L),
            any(BigDecimal.class),
            eq("CLP"),
            anyString()
        )).thenReturn(
            new PagosClient.ResultadoReembolso(
                "PAGO-PRUEBA",
                PagosClient.EstadoOperacion.CONFIRMADA,
                monto,
                "CLP"
            )
        );

        ReembolsoResponse completado =
            procesamiento.ejecutar(id, administrador);

        assertEquals(
            EstadoReembolso.COMPLETADO,
            completado.estado()
        );

        assertThrows(
            ConflictoDevolucionException.class,
            () -> procesamiento.ejecutar(
                id, administrador
            )
        );

        verify(pagos, times(1))
            .ejecutarReembolso(
                anyLong(),
                any(BigDecimal.class),
                anyString(),
                anyString()
            );

        DevolucionResponse finalizada =
            finalizacion.finalizar(
                id, administrador
            );

        assertEquals(
            EstadoDevolucion.FINALIZADA,
            finalizada.estado()
        );

        assertNotNull(finalizada.fechaResolucion());
    }

    private static Authentication usuario(
            String correo,
            String rol) {

        return new UsernamePasswordAuthenticationToken(
            correo,
            null,
            List.of(new SimpleGrantedAuthority(rol))
        );
    }
}