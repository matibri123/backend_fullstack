package com.backend.backend.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class SecurityRolesIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private CustomUserDetailsService userDetailsService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    private String generarAccessTokenPara(String correo) {
        UserDetails userDetails = userDetailsService.loadUserByUsername(correo);
        return jwtService.generarToken(userDetails);
    }

    @Test
    void crearProductoSinTokenRetorna401() throws Exception {
        String payload = """
                {
                  "id": "PR999",
                  "nombre": "Producto Sin Token",
                  "categoriaId": 1,
                  "imagen": "/img/Polera.jpg",
                  "precio": 10000,
                  "stock": 5,
                  "descripcion": "Test"
                }
                """;

        mockMvc.perform(post("/api/v1/productos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void clienteNoPuedeCrearProductoRetorna403() throws Exception {
        String tokenCliente = generarAccessTokenPara("cliente@modaexpress.cl");
        String payload = """
                {
                  "id": "PR998",
                  "nombre": "Producto Cliente",
                  "categoriaId": 1,
                  "imagen": "/img/Polera.jpg",
                  "precio": 10000,
                  "stock": 5,
                  "descripcion": "Test"
                }
                """;

        mockMvc.perform(post("/api/v1/productos")
                        .header("Authorization", "Bearer " + tokenCliente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void vendedorNoPuedeCrearProductoPeroSiPuedeListarBoletas() throws Exception {
        String tokenVendedor = generarAccessTokenPara("vendedor@modaexpress.cl");
        String payload = """
                {
                  "id": "PR997",
                  "nombre": "Producto Vendedor",
                  "categoriaId": 1,
                  "imagen": "/img/Polera.jpg",
                  "precio": 10000,
                  "stock": 5,
                  "descripcion": "Test"
                }
                """;

        mockMvc.perform(post("/api/v1/productos")
                        .header("Authorization", "Bearer " + tokenVendedor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/boletas")
                        .header("Authorization", "Bearer " + tokenVendedor))
                .andExpect(status().isOk());
    }

    @Test
    void adminPuedeCrearCategoriaRetorna201() throws Exception {
        String tokenAdmin = generarAccessTokenPara("admin@modaexpress.cl");
        String nombreUnico = "ACCESORIOS_" + System.currentTimeMillis();
        String payload = String.format("""
                {
                  "nombre": "%s"
                }
                """, nombreUnico);

        mockMvc.perform(post("/api/v1/categorias")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value(nombreUnico));
    }

    @Test
    void refreshTokenNoSirveComoAccessTokenRetorna401() throws Exception {
        UserDetails adminDetails = userDetailsService.loadUserByUsername("admin@modaexpress.cl");
        String refreshToken = jwtService.generarRefreshToken(adminDetails);

        mockMvc.perform(get("/api/v1/boletas")
                        .header("Authorization", "Bearer " + refreshToken))
                .andExpect(status().isUnauthorized());
    }
}