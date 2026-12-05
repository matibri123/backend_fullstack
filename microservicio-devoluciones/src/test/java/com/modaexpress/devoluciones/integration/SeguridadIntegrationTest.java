package com.modaexpress.devoluciones.integration;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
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

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT
)
@ActiveProfiles("test")
class SeguridadIntegrationTest {

    @LocalServerPort
    private int puerto;

    private final HttpClient cliente = HttpClient.newHttpClient();

    private static final String API = "/api/v1/devoluciones";

    @Test
    void servidorDisponible() throws Exception {
        assertEquals(200, consultar("/actuator/health", null));
    }

    @Test
    void rechazaSolicitudSinToken() throws Exception {
        assertEquals(401, consultar(API + "/estadisticas", null));
    }

    @Test
    void rechazaTokenInvalido() throws Exception {
        assertEquals(401, consultar(API, "token-invalido"));
    }

    @Test
    void administradorConsultaEstadisticas() throws Exception {
        assertEquals(200, consultar(
            API + "/estadisticas",
            token("ROLE_ADMIN", 3600, "access", "microservicio-devoluciones")
        ));
    }

    @Test
    void clienteNoConsultaEstadisticas() throws Exception {
        assertEquals(403, consultar(
            API + "/estadisticas",
            token("ROLE_CLIENTE", 3600, "access", "microservicio-devoluciones")
        ));
    }

    @Test
    void clienteConsultaDevolucionesPropias() throws Exception {
        assertEquals(200, consultar(
            API + "/mis-devoluciones",
            token("ROLE_CLIENTE", 3600, "access", "microservicio-devoluciones")
        ));
    }

    @Test
    void vendedorSinPermisos() throws Exception {
        assertEquals(403, consultar(
            API,
            token("ROLE_VENDEDOR", 3600, "access", "microservicio-devoluciones")
        ));
    }

    @Test
    void rechazaTokenExpirado() throws Exception {
        assertEquals(401, consultar(
            API,
            token("ROLE_ADMIN", -3600, "access", "microservicio-devoluciones")
        ));
    }

    @Test
    void rechazaRefreshToken() throws Exception {
        assertEquals(401, consultar(
            API,
            token("ROLE_ADMIN", 3600, "refresh", "microservicio-devoluciones")
        ));
    }

    @Test
    void rechazaAudienciaIncorrecta() throws Exception {
        assertEquals(401, consultar(
            API,
            token("ROLE_ADMIN", 3600, "access", "otro-servicio")
        ));
    }

    @Test
    void rechazaRolDesconocido() throws Exception {
        assertEquals(401, consultar(
            API,
            token("ROLE_DESCONOCIDO", 3600, "access", "microservicio-devoluciones")
        ));
    }

    @Test
    void devolucionInexistente() throws Exception {
        assertEquals(404, consultar(
            API + "/999999999",
            token("ROLE_ADMIN", 3600, "access", "microservicio-devoluciones")
        ));
    }

    private int consultar(
            String ruta,
            String token) throws Exception {

        HttpRequest.Builder builder = HttpRequest.newBuilder(
            URI.create("http://localhost:" + puerto + ruta)
        ).timeout(Duration.ofSeconds(10)).GET();

        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }

        return cliente.send(
            builder.build(),
            HttpResponse.BodyHandlers.ofString()
        ).statusCode();
    }

    private String token(
            String rol,
            long duracion,
            String tipo,
            String audiencia) throws Exception {

        String secreto = System.getenv("JWT_DEVOLUCIONES_SECRET");

        assertNotNull(secreto);

        long ahora = Instant.now().getEpochSecond();

        String header = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";

        String payload = String.format(
            "{\"sub\":\"prueba@devoluciones.test\","
            + "\"rol\":\"%s\","
            + "\"tipo\":\"%s\","
            + "\"iss\":\"modaexpress-devoluciones\","
            + "\"aud\":[\"%s\"],"
            + "\"iat\":%d,"
            + "\"exp\":%d}",
            rol,
            tipo,
            audiencia,
            ahora - 7200,
            ahora + duracion
        );

        String contenido =
            codificar(header.getBytes(StandardCharsets.UTF_8))
            + "."
            + codificar(payload.getBytes(StandardCharsets.UTF_8));

        Mac mac = Mac.getInstance("HmacSHA256");

        mac.init(new SecretKeySpec(
            Base64.getDecoder().decode(secreto),
            "HmacSHA256"
        ));

        String firma = codificar(
            mac.doFinal(contenido.getBytes(StandardCharsets.UTF_8))
        );

        return contenido + "." + firma;
    }

    private String codificar(byte[] datos) {
        return Base64.getUrlEncoder()
            .withoutPadding()
            .encodeToString(datos);
    }
}
