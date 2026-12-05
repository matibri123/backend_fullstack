package com.modaexpress.auditoria.exception;

import com.modaexpress.auditoria.model.TipoEvento;
import com.modaexpress.auditoria.service.SecurityAuditService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private static final String MENSAJE_ERROR_INTERNO =
            "Ocurrio un error interno en el servidor.";

    private final SecurityAuditService securityAuditService;

    public GlobalExceptionHandler(
            SecurityAuditService securityAuditService) {

        this.securityAuditService = securityAuditService;
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponse> manejarResponseStatus(
            ResponseStatusException ex,
            HttpServletRequest request) {

        HttpStatusCode status = ex.getStatusCode();

        if (status.value() == 403) {

            securityAuditService.registrarIncidente(
                    TipoEvento.ACCESO_DENEGADO,
                    "VALIDACION_IDENTIDAD_SERVICIO",
                    request
            );
        }

        String mensaje = status.is5xxServerError()
                ? MENSAJE_ERROR_INTERNO
                : ex.getReason();

        if (mensaje == null) {
            mensaje = "No fue posible procesar la solicitud.";
        }

        ResponseEntity<ErrorResponse> respuesta =
                construirRespuesta(
                        status,
                        mensaje,
                        request,
                        Map.of()
                );

        return ResponseEntity
                .status(status)
                .headers(ex.getHeaders())
                .body(respuesta.getBody());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> manejarValidaciones(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {

        Map<String, String> detalles = new LinkedHashMap<>();

        ex.getBindingResult().getFieldErrors().forEach(error ->
                detalles.put(
                        error.getField(),
                        error.getDefaultMessage()
                )
        );

        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                "Los datos enviados no son validos.",
                request,
                detalles
        );
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> manejarRestricciones(
            ConstraintViolationException ex,
            HttpServletRequest request) {

        Map<String, String> detalles = new LinkedHashMap<>();

        ex.getConstraintViolations().forEach(error ->
                detalles.put(
                        error.getPropertyPath().toString(),
                        error.getMessage()
                )
        );

        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                "La solicitud incumple las restricciones de validacion.",
                request,
                detalles
        );
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> manejarJsonInvalido(
            HttpMessageNotReadableException ex,
            HttpServletRequest request) {

        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                "El cuerpo JSON contiene datos invalidos.",
                request,
                Map.of()
        );
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> manejarTipoIncorrecto(
            MethodArgumentTypeMismatchException ex,
            HttpServletRequest request) {

        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                "El parametro enviado tiene un valor incorrecto.",
                request,
                Map.of(
                        ex.getName(),
                        "Valor no permitido."
                )
        );
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> manejarAutenticacion(
            AuthenticationException ex,
            HttpServletRequest request) {

        securityAuditService.registrarIncidente(
                TipoEvento.ACCESO_DENEGADO,
                "AUTENTICACION_REQUERIDA",
                request
        );

        ResponseEntity<ErrorResponse> respuesta =
                construirRespuesta(
                        HttpStatus.UNAUTHORIZED,
                        "Autenticacion requerida o credenciales invalidas.",
                        request,
                        Map.of()
                );

        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .header("WWW-Authenticate", "Bearer")
                .body(respuesta.getBody());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> manejarAccesoDenegado(
            AccessDeniedException ex,
            HttpServletRequest request) {

        securityAuditService.registrarIncidente(
                TipoEvento.ACCESO_DENEGADO,
                "VALIDACION_PERMISOS_MVC",
                request
        );

        return construirRespuesta(
                HttpStatus.FORBIDDEN,
                "No tienes permisos para realizar esta operacion.",
                request,
                Map.of()
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> manejarErrorInesperado(
            Exception ex,
            HttpServletRequest request) {

        if (ex instanceof org.springframework.web.ErrorResponse error) {

            HttpStatusCode status = error.getStatusCode();

            String mensaje = status.is5xxServerError()
                    ? MENSAJE_ERROR_INTERNO
                    : "No fue posible procesar la solicitud.";

            ResponseEntity<ErrorResponse> respuesta =
                    construirRespuesta(
                            status,
                            mensaje,
                            request,
                            Map.of()
                    );

            return ResponseEntity
                    .status(status)
                    .headers(error.getHeaders())
                    .body(respuesta.getBody());
        }

        logger.error(
                "Excepcion interna de tipo {}",
                ex.getClass().getSimpleName()
        );

        return construirRespuesta(
                HttpStatus.INTERNAL_SERVER_ERROR,
                MENSAJE_ERROR_INTERNO,
                request,
                Map.of()
        );
    }

    private ResponseEntity<ErrorResponse> construirRespuesta(
            HttpStatusCode status,
            String mensaje,
            HttpServletRequest request,
            Map<String, String> detalles) {

        HttpStatus httpStatus = HttpStatus.resolve(status.value());

        String nombreError = httpStatus != null
                ? httpStatus.getReasonPhrase()
                : "HTTP Error";

        if (status.is5xxServerError()) {

            logger.error(
                    "Error HTTP {} en {}",
                    status.value(),
                    request.getRequestURI()
            );
        }

        ErrorResponse respuesta = new ErrorResponse(
                Instant.now(),
                status.value(),
                nombreError,
                mensaje,
                request.getRequestURI(),
                detalles
        );

        return ResponseEntity
                .status(status)
                .body(respuesta);
    }
}