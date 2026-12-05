package com.modaexpress.auditoria.security;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
        "spring.datasource.url=jdbc:h2:mem:auditoria_security_test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
    }
)
@ActiveProfiles("test")
class SecurityIntegrationTest {

    @Value("${local.server.port}")
    private int puerto;

    @Value("${auditoria.jwt.secret}")
    private String jwtSecret;

    @Value("${auditoria.servicios.backend-fullstack}")
    private String apiKeyBackend;

    private final HttpClient cliente =
        HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private static final String BASE =
        "/api/v1/auditoria";

    private String codificar(byte[] contenido) {

        return Base64.getUrlEncoder()
            .withoutPadding()
            .encodeToString(contenido);
    }

    private String generarToken(
            String rol,
            String tipo,
            long duracion,
            boolean firmaValida) throws Exception {

        long ahora = Instant.now().getEpochSecond();

        String header = """
            {"alg":"HS256","typ":"JWT"}
            """;

        String payload = """
            {
                "sub":"admin-test@modaexpress.cl",
                "rol":"%s",
                "tipo":"%s",
                "iat":%d,
                "exp":%d
            }
            """.formatted(
                rol,
                tipo,
                ahora - 600,
                ahora + duracion
            );

        String contenido =
            codificar(header.getBytes(
                StandardCharsets.UTF_8
            ))
            + "."
            + codificar(payload.getBytes(
                StandardCharsets.UTF_8
            ));

        byte[] clave = Base64.getDecoder()
            .decode(jwtSecret);

        if (!firmaValida) {
            clave[0] ^= 1;
        }

        Mac mac = Mac.getInstance("HmacSHA256");

        mac.init(
            new SecretKeySpec(
                clave,
                "HmacSHA256"
            )
        );

        byte[] firma = mac.doFinal(
            contenido.getBytes(
                StandardCharsets.UTF_8
            )
        );

        return contenido + "." + codificar(firma);
    }

    private String tokenAdmin() throws Exception {

        return generarToken(
            "ROLE_ADMIN",
            "access",
            1800,
            true
        );
    }

    private HttpResponse<String> get(
            String ruta,
            String token) throws Exception {

        HttpRequest.Builder builder =
            HttpRequest.newBuilder()
                .uri(URI.create(
                    "http://localhost:" + puerto + ruta
                ))
                .timeout(Duration.ofSeconds(15))
                .GET();

        if (token != null) {

            builder.header(
                "Authorization",
                "Bearer " + token
            );
        }

        return cliente.send(
            builder.build(),
            HttpResponse.BodyHandlers.ofString()
        );
    }

    private HttpResponse<String> post(
            String servicio,
            String apiKey,
            String json) throws Exception {

        HttpRequest.Builder builder =
            HttpRequest.newBuilder()
                .uri(URI.create(
                    "http://localhost:"
                    + puerto
                    + BASE
                    + "/eventos"
                ))
                .timeout(Duration.ofSeconds(15))
                .header(
                    "Content-Type",
                    "application/json"
                )
                .POST(
                    HttpRequest.BodyPublishers.ofString(json)
                );

        if (servicio != null) {
            builder.header(
                "X-Service-Name",
                servicio
            );
        }

        if (apiKey != null) {
            builder.header(
                "X-API-Key",
                apiKey
            );
        }

        return cliente.send(
            builder.build(),
            HttpResponse.BodyHandlers.ofString()
        );
    }

    private String crearEventoJson(
            String microservicio,
            String correlationId) {

        return """
            {
                "usuarioId":1,
                "tipoEvento":"LOGIN_EXITOSO",
                "microservicio":"%s",
                "accion":"INICIAR_SESION",
                "recurso":"USUARIO-1",
                "resultado":"EXITOSO",
                "direccionIp":"192.0.2.100",
                "correlationId":"%s"
            }
            """.formatted(
                microservicio,
                correlationId
            );
    }

    @Test
    void debePermitirConsultarHealth() throws Exception {

        HttpResponse<String> respuesta =
            get("/actuator/health", null);

        assertEquals(
            200,
            respuesta.statusCode()
        );

        assertTrue(
            respuesta.body().contains("UP")
        );
    }

    @Test
    void debeRechazarSolicitudSinToken() throws Exception {

        HttpResponse<String> respuesta =
            get(BASE + "/eventos", null);

        assertEquals(
            401,
            respuesta.statusCode()
        );

        assertTrue(
            respuesta.body().contains("Unauthorized")
        );
    }

    @Test
    void debePermitirAccesoAdministrador() throws Exception {

        HttpResponse<String> respuesta =
            get(
                BASE + "/estadisticas",
                tokenAdmin()
            );

        assertEquals(
            200,
            respuesta.statusCode()
        );

        assertTrue(
            respuesta.body().contains("totalEventos")
        );
    }

    @Test
    void debeRechazarClienteSinPermisos() throws Exception {

        String tokenCliente = generarToken(
            "ROLE_CLIENTE",
            "access",
            1800,
            true
        );

        HttpResponse<String> respuesta =
            get(
                BASE + "/eventos",
                tokenCliente
            );

        assertEquals(
            403,
            respuesta.statusCode()
        );

        assertTrue(
            respuesta.body().contains("Forbidden")
        );
    }

    @Test
    void debeRechazarVendedorSinPermisos() throws Exception {

        String tokenVendedor = generarToken(
            "ROLE_VENDEDOR",
            "access",
            1800,
            true
        );

        HttpResponse<String> respuesta =
            get(
                BASE + "/alertas",
                tokenVendedor
            );

        assertEquals(
            403,
            respuesta.statusCode()
        );
    }

    @Test
    void debeRechazarTokenMalformado() throws Exception {

        HttpResponse<String> respuesta =
            get(
                BASE + "/eventos",
                "token-invalido"
            );

        assertEquals(
            401,
            respuesta.statusCode()
        );
    }

    @Test
    void debeRechazarTokenExpirado() throws Exception {

        String tokenExpirado = generarToken(
            "ROLE_ADMIN",
            "access",
            -120,
            true
        );

        HttpResponse<String> respuesta =
            get(
                BASE + "/eventos",
                tokenExpirado
            );

        assertEquals(
            401,
            respuesta.statusCode()
        );
    }

    @Test
    void debeRechazarFirmaJwtInvalida() throws Exception {

        String tokenAlterado = generarToken(
            "ROLE_ADMIN",
            "access",
            1800,
            false
        );

        HttpResponse<String> respuesta =
            get(
                BASE + "/estadisticas",
                tokenAlterado
            );

        assertEquals(
            401,
            respuesta.statusCode()
        );
    }

    @Test
    void debeRechazarRefreshToken() throws Exception {

        String refreshToken = generarToken(
            "ROLE_ADMIN",
            "refresh",
            1800,
            true
        );

        HttpResponse<String> respuesta =
            get(
                BASE + "/eventos",
                refreshToken
            );

        assertEquals(
            401,
            respuesta.statusCode()
        );
    }

    @Test
    void debeRechazarPostSinCredenciales() throws Exception {

        HttpResponse<String> respuesta =
            post(
                null,
                null,
                "{}"
            );

        assertEquals(
            401,
            respuesta.statusCode()
        );
    }

    @Test
    void debeRechazarApiKeyIncorrecta() throws Exception {

        HttpResponse<String> respuesta =
            post(
                "backend-fullstack",
                "clave-incorrecta",
                "{}"
            );

        assertEquals(
            401,
            respuesta.statusCode()
        );
    }

    @Test
    void debeRegistrarEventoConApiKeyValida() throws Exception {

        String correlationId =
            UUID.randomUUID().toString();

        HttpResponse<String> respuesta =
            post(
                "backend-fullstack",
                apiKeyBackend,
                crearEventoJson(
                    "backend-fullstack",
                    correlationId
                )
            );

        assertEquals(
            201,
            respuesta.statusCode()
        );

        assertTrue(
            respuesta.body().contains(correlationId)
        );

        assertTrue(
            respuesta.body().contains("LOGIN_EXITOSO")
        );

        HttpResponse<String> consulta =
            get(
                BASE + "/eventos?correlationId="
                + correlationId,
                tokenAdmin()
            );

        assertEquals(
            200,
            consulta.statusCode()
        );

        assertTrue(
            consulta.body().contains(correlationId)
        );
    }

    @Test
    void debeImpedirSuplantacionDeServicio() throws Exception {

        HttpResponse<String> respuesta =
            post(
                "backend-fullstack",
                apiKeyBackend,
                crearEventoJson(
                    "microservicio-pagos",
                    UUID.randomUUID().toString()
                )
            );

        assertEquals(
            403,
            respuesta.statusCode()
        );
    }

    @Test
    void debeRechazarDatosInvalidos() throws Exception {

        HttpResponse<String> respuesta =
            post(
                "backend-fullstack",
                apiKeyBackend,
                "{}"
            );

        assertEquals(
            400,
            respuesta.statusCode()
        );

        assertTrue(
            respuesta.body().contains("detalles")
        );
    }

    @Test
    void debeRechazarPaginacionInvalida() throws Exception {

        HttpResponse<String> respuesta =
            get(
                BASE + "/eventos?page=-1&size=20",
                tokenAdmin()
            );

        assertEquals(
            400,
            respuesta.statusCode()
        );
    }

    @Test
    void debeRechazarMultiplesFiltros() throws Exception {

        HttpResponse<String> respuesta =
            get(
                BASE
                + "/eventos?tipoEvento=LOGIN_FALLIDO"
                + "&severidad=BAJA",
                tokenAdmin()
            );

        assertEquals(
            400,
            respuesta.statusCode()
        );
    }

    @Test
    void debeResponder404ParaEventoInexistente()
            throws Exception {

        HttpResponse<String> respuesta =
            get(
                BASE + "/eventos/999999999",
                tokenAdmin()
            );

        assertEquals(
            404,
            respuesta.statusCode()
        );
    }

    @Test
    void debeRechazarRutasNoAutorizadas() throws Exception {

        HttpResponse<String> respuesta =
            get(
                "/ruta-no-autorizada",
                tokenAdmin()
            );

        assertEquals(
            403,
            respuesta.statusCode()
        );
    }
}