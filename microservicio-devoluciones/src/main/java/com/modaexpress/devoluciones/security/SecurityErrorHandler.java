package com.modaexpress.devoluciones.security;

import com.modaexpress.devoluciones.dto.ErrorResponse;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import org.springframework.security.core.AuthenticationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;

import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Component
public class SecurityErrorHandler implements
        AuthenticationEntryPoint,
        AccessDeniedHandler {

    private final JsonMapper jsonMapper;

    public SecurityErrorHandler(
            JsonMapper jsonMapper) {

        this.jsonMapper = jsonMapper;
    }

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception)
            throws IOException {

        response.setHeader(
            "WWW-Authenticate",
            "Bearer"
        );

        responder(
            request,
            response,
            HttpStatus.UNAUTHORIZED,
            "AUTENTICACION_REQUERIDA",
            "Token ausente, invalido o expirado"
        );
    }

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException exception)
            throws IOException {

        responder(
            request,
            response,
            HttpStatus.FORBIDDEN,
            "ACCESO_DENEGADO",
            "No dispone de permisos para esta operacion"
        );
    }

    private void responder(
            HttpServletRequest request,
            HttpServletResponse response,
            HttpStatus status,
            String codigo,
            String mensaje)
            throws IOException {

        response.setStatus(status.value());

        response.setContentType(
            MediaType.APPLICATION_JSON_VALUE
        );

        response.setCharacterEncoding("UTF-8");

        response.setHeader(
            "Cache-Control",
            "no-store"
        );

        ErrorResponse error = new ErrorResponse(
            Instant.now(),
            status.value(),
            status.getReasonPhrase(),
            codigo,
            mensaje,
            request.getRequestURI(),
            UUID.randomUUID().toString(),
            Map.of()
        );

        response.getWriter().write(
            jsonMapper.writeValueAsString(error)
        );
    }
}
