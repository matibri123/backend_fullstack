package com.modaexpress.devoluciones.exception;

import com.modaexpress.devoluciones.dto.ErrorResponse;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import jakarta.persistence.OptimisticLockException;
import jakarta.persistence.PessimisticLockException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.PessimisticLockingFailureException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;

import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger LOGGER =
        LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<ErrorResponse> manejarNoEncontrado(
            RecursoNoEncontradoException exception,
            HttpServletRequest request) {

        return responder(
            HttpStatus.NOT_FOUND,
            "RECURSO_NO_ENCONTRADO",
            exception.getMessage(),
            request,
            Map.of()
        );
    }

    @ExceptionHandler(OperacionInvalidaException.class)
    public ResponseEntity<ErrorResponse> manejarOperacionInvalida(
            OperacionInvalidaException exception,
            HttpServletRequest request) {

        return responder(
            HttpStatus.BAD_REQUEST,
            "OPERACION_INVALIDA",
            exception.getMessage(),
            request,
            Map.of()
        );
    }

    @ExceptionHandler({
        AccesoDenegadoException.class,
        org.springframework.security.access.AccessDeniedException.class
    })
    public ResponseEntity<ErrorResponse> manejarAccesoDenegado(
            Exception exception,
            HttpServletRequest request) {

        return responder(
            HttpStatus.FORBIDDEN,
            "ACCESO_DENEGADO",
            "No dispone de permisos para esta operacion",
            request,
            Map.of()
        );
    }

    @ExceptionHandler(ConflictoDevolucionException.class)
    public ResponseEntity<ErrorResponse> manejarConflicto(
            ConflictoDevolucionException exception,
            HttpServletRequest request) {

        return responder(
            HttpStatus.CONFLICT,
            "CONFLICTO_DEVOLUCION",
            exception.getMessage(),
            request,
            Map.of()
        );
    }

    @ExceptionHandler(ValidacionCompraException.class)
    public ResponseEntity<ErrorResponse> manejarCompraInvalida(
            ValidacionCompraException exception,
            HttpServletRequest request) {

        return responder(
            HttpStatus.valueOf(422),
            "COMPRA_NO_VALIDADA",
            exception.getMessage(),
            request,
            Map.of()
        );
    }

    @ExceptionHandler(ServicioExternoNoDisponibleException.class)
    public ResponseEntity<ErrorResponse> manejarServicioExterno(
            ServicioExternoNoDisponibleException exception,
            HttpServletRequest request) {

        return responder(
            HttpStatus.SERVICE_UNAVAILABLE,
            "SERVICIO_EXTERNO_NO_DISPONIBLE",
            "No fue posible verificar la operacion",
            request,
            Map.of()
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> manejarValidacion(
            MethodArgumentNotValidException exception,
            HttpServletRequest request) {

        Map<String, String> detalles =
            new LinkedHashMap<>();

        exception.getBindingResult()
            .getFieldErrors()
            .forEach(error ->

                detalles.putIfAbsent(
                    error.getField(),
                    "Valor invalido o requerido"
                )
            );

        return responder(
            HttpStatus.BAD_REQUEST,
            "ERROR_VALIDACION",
            "La solicitud contiene datos invalidos",
            request,
            detalles
        );
    }

    @ExceptionHandler({
        ConstraintViolationException.class,
        HandlerMethodValidationException.class
    })
    public ResponseEntity<ErrorResponse> manejarRestricciones(
            Exception exception,
            HttpServletRequest request) {

        return responder(
            HttpStatus.BAD_REQUEST,
            "RESTRICCION_INVALIDA",
            "Uno o mas parametros incumplen las restricciones",
            request,
            Map.of()
        );
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> manejarJsonInvalido(
            HttpMessageNotReadableException exception,
            HttpServletRequest request) {

        return responder(
            HttpStatus.BAD_REQUEST,
            "JSON_INVALIDO",
            "El cuerpo de la solicitud contiene datos invalidos",
            request,
            Map.of()
        );
    }

    @ExceptionHandler({
        MethodArgumentTypeMismatchException.class,
        MissingServletRequestParameterException.class
    })
    public ResponseEntity<ErrorResponse> manejarParametroInvalido(
            Exception exception,
            HttpServletRequest request) {

        return responder(
            HttpStatus.BAD_REQUEST,
            "PARAMETRO_INVALIDO",
            "Los parametros de la solicitud no son validos",
            request,
            Map.of()
        );
    }

    @ExceptionHandler({
        OptimisticLockException.class,
        OptimisticLockingFailureException.class,
        PessimisticLockException.class,
        PessimisticLockingFailureException.class
    })
    public ResponseEntity<ErrorResponse> manejarConcurrencia(
            Exception exception,
            HttpServletRequest request) {

        return responder(
            HttpStatus.CONFLICT,
            "CONFLICTO_CONCURRENCIA",
            "La operacion presenta un conflicto concurrente",
            request,
            Map.of()
        );
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> manejarIntegridad(
            DataIntegrityViolationException exception,
            HttpServletRequest request) {

        return responder(
            HttpStatus.CONFLICT,
            "CONFLICTO_INTEGRIDAD",
            "La operacion incumple una restriccion de integridad",
            request,
            Map.of()
        );
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> manejarRutaNoEncontrada(
            NoResourceFoundException exception,
            HttpServletRequest request) {

        return responder(
            HttpStatus.NOT_FOUND,
            "RUTA_NO_ENCONTRADA",
            "El recurso solicitado no existe",
            request,
            Map.of()
        );
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> manejarMetodoNoPermitido(
            HttpRequestMethodNotSupportedException exception,
            HttpServletRequest request) {

        ResponseEntity<ErrorResponse> respuesta =
            responder(
                HttpStatus.METHOD_NOT_ALLOWED,
                "METODO_NO_PERMITIDO",
                "El metodo HTTP no esta permitido",
                request,
                Map.of()
            );

        return ResponseEntity
            .status(respuesta.getStatusCode())
            .headers(exception.getHeaders())
            .body(respuesta.getBody());
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponse> manejarFormatoNoSoportado(
            HttpMediaTypeNotSupportedException exception,
            HttpServletRequest request) {

        return responder(
            HttpStatus.UNSUPPORTED_MEDIA_TYPE,
            "FORMATO_NO_SOPORTADO",
            "El formato de la solicitud no esta soportado",
            request,
            Map.of()
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> manejarErrorInterno(
            Exception exception,
            HttpServletRequest request) {

        return responder(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "ERROR_INTERNO",
            "Ocurrio un error interno al procesar la solicitud",
            request,
            Map.of()
        );
    }

    private ResponseEntity<ErrorResponse> responder(
            HttpStatus status,
            String codigo,
            String mensaje,
            HttpServletRequest request,
            Map<String, String> detalles) {

        String identificadorError =
            UUID.randomUUID().toString();

        if (status.is5xxServerError()) {

            LOGGER.error(
                "Error API: id={}, status={}, codigo={}",
                identificadorError,
                status.value(),
                codigo
            );

        } else {

            LOGGER.debug(
                "Error API: id={}, status={}, codigo={}",
                identificadorError,
                status.value(),
                codigo
            );
        }

        ErrorResponse respuesta = new ErrorResponse(
            Instant.now(),
            status.value(),
            status.getReasonPhrase(),
            codigo,
            mensaje,
            request.getRequestURI(),
            identificadorError,
            Map.copyOf(detalles)
        );

        return ResponseEntity
            .status(status)
            .body(respuesta);
    }
}
