package com.modaexpress.auditoria.security;

import com.modaexpress.auditoria.exception.ErrorResponse;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;

@Component
public class SecurityErrorWriter {

    private final JsonMapper jsonMapper;

    public SecurityErrorWriter(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    public void escribir(
            HttpServletRequest request,
            HttpServletResponse response,
            HttpStatus status,
            String mensaje) throws IOException {

        if (response.isCommitted()) {
            return;
        }

        response.setStatus(status.value());

        response.setContentType("application/json");

        response.setCharacterEncoding(
                StandardCharsets.UTF_8.name()
        );

        ErrorResponse error = new ErrorResponse(
                Instant.now(),
                status.value(),
                status.getReasonPhrase(),
                mensaje,
                request.getRequestURI(),
                Map.of()
        );

        response.getWriter().write(
                jsonMapper.writeValueAsString(error)
        );
    }
}