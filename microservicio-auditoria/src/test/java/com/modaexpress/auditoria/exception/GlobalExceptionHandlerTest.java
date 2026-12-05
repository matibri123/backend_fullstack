package com.modaexpress.auditoria.exception;

import com.modaexpress.auditoria.model.TipoEvento;
import com.modaexpress.auditoria.service.SecurityAuditService;

import jakarta.servlet.http.HttpServletRequest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;
    private SecurityAuditService securityAuditService;
    private HttpServletRequest request;

    @BeforeEach
    void configurar() {

        securityAuditService =
            mock(SecurityAuditService.class);

        request =
            mock(HttpServletRequest.class);

        handler = new GlobalExceptionHandler(
            securityAuditService
        );

        when(request.getRequestURI())
            .thenReturn("/api/v1/auditoria/eventos");
    }

    @Test
    void debeControlarErrorInternoInesperado() {

        RuntimeException excepcion =
            new RuntimeException(
                "Error interno simulado"
            );

        ResponseEntity<ErrorResponse> respuesta =
            handler.manejarErrorInesperado(
                excepcion,
                request
            );

        assertEquals(
            HttpStatus.INTERNAL_SERVER_ERROR,
            respuesta.getStatusCode()
        );

        assertNotNull(respuesta.getBody());

        assertEquals(
            500,
            respuesta.getBody().status()
        );

        assertEquals(
            "Internal Server Error",
            respuesta.getBody().error()
        );

        assertEquals(
            "Ocurrio un error interno en el servidor.",
            respuesta.getBody().mensaje()
        );

        assertNotNull(
            respuesta.getBody().timestamp()
        );
    }

    @Test
    void noDebeExponerInformacionSensible() {

        RuntimeException excepcion =
            new RuntimeException(
                "SQLException password=CLAVE_SIMULADA"
                + " jdbc:mysql://localhost:3306"
            );

        ResponseEntity<ErrorResponse> respuesta =
            handler.manejarErrorInesperado(
                excepcion,
                request
            );

        assertNotNull(respuesta.getBody());

        String contenido =
            respuesta.getBody().toString();

        assertFalse(
            contenido.contains("SQLException")
        );

        assertFalse(
            contenido.contains("CLAVE_SIMULADA")
        );

        assertFalse(
            contenido.contains("jdbc:mysql")
        );

        assertTrue(
            respuesta.getBody().detalles().isEmpty()
        );
    }

    @Test
    void debeOcultarDetallesDeError500Conocido() {

        ResponseStatusException excepcion =
            new ResponseStatusException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Error de conexion con base de datos"
            );

        ResponseEntity<ErrorResponse> respuesta =
            handler.manejarResponseStatus(
                excepcion,
                request
            );

        assertEquals(
            HttpStatus.INTERNAL_SERVER_ERROR,
            respuesta.getStatusCode()
        );

        assertNotNull(respuesta.getBody());

        assertEquals(
            "Ocurrio un error interno en el servidor.",
            respuesta.getBody().mensaje()
        );

        assertFalse(
            respuesta.getBody().toString()
                .contains("base de datos")
        );
    }

    @Test
    void debeConservarError404() {

        ResponseStatusException excepcion =
            new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Evento de auditoria no encontrado"
            );

        ResponseEntity<ErrorResponse> respuesta =
            handler.manejarResponseStatus(
                excepcion,
                request
            );

        assertEquals(
            HttpStatus.NOT_FOUND,
            respuesta.getStatusCode()
        );

        assertNotNull(respuesta.getBody());

        assertEquals(
            404,
            respuesta.getBody().status()
        );

        assertEquals(
            "Evento de auditoria no encontrado",
            respuesta.getBody().mensaje()
        );
    }

    @Test
    void debeConservarError405() {

        HttpRequestMethodNotSupportedException excepcion =
            new HttpRequestMethodNotSupportedException(
                "PUT",
                List.of("GET", "POST")
            );

        ResponseEntity<ErrorResponse> respuesta =
            handler.manejarErrorInesperado(
                excepcion,
                request
            );

        assertEquals(
            HttpStatus.METHOD_NOT_ALLOWED,
            respuesta.getStatusCode()
        );

        assertNotNull(respuesta.getBody());

        assertEquals(
            405,
            respuesta.getBody().status()
        );

        assertNotNull(
            respuesta.getHeaders()
                .getFirst("Allow")
        );
    }

    @Test
    void debeConservarError415() {

        HttpMediaTypeNotSupportedException excepcion =
            new HttpMediaTypeNotSupportedException(
                "Formato de contenido no permitido"
            );

        ResponseEntity<ErrorResponse> respuesta =
            handler.manejarErrorInesperado(
                excepcion,
                request
            );

        assertEquals(
            HttpStatus.UNSUPPORTED_MEDIA_TYPE,
            respuesta.getStatusCode()
        );

        assertNotNull(respuesta.getBody());

        assertEquals(
            415,
            respuesta.getBody().status()
        );
    }

    @Test
    void debeControlarAutenticacionInvalida() {

        BadCredentialsException excepcion =
            new BadCredentialsException(
                "Credenciales incorrectas"
            );

        ResponseEntity<ErrorResponse> respuesta =
            handler.manejarAutenticacion(
                excepcion,
                request
            );

        assertEquals(
            HttpStatus.UNAUTHORIZED,
            respuesta.getStatusCode()
        );

        assertEquals(
            "Bearer",
            respuesta.getHeaders()
                .getFirst("WWW-Authenticate")
        );

        verify(securityAuditService)
            .registrarIncidente(
                TipoEvento.ACCESO_DENEGADO,
                "AUTENTICACION_REQUERIDA",
                request
            );
    }

    @Test
    void debeControlarAccesoDenegado() {

        AccessDeniedException excepcion =
            new AccessDeniedException(
                "Acceso no autorizado"
            );

        ResponseEntity<ErrorResponse> respuesta =
            handler.manejarAccesoDenegado(
                excepcion,
                request
            );

        assertEquals(
            HttpStatus.FORBIDDEN,
            respuesta.getStatusCode()
        );

        assertNotNull(respuesta.getBody());

        assertEquals(
            403,
            respuesta.getBody().status()
        );

        verify(securityAuditService)
            .registrarIncidente(
                TipoEvento.ACCESO_DENEGADO,
                "VALIDACION_PERMISOS_MVC",
                request
            );
    }
}