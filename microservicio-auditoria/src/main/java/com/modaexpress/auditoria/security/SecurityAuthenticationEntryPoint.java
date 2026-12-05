package com.modaexpress.auditoria.security;

import com.modaexpress.auditoria.model.TipoEvento;
import com.modaexpress.auditoria.service.SecurityAuditService;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class SecurityAuthenticationEntryPoint
        implements AuthenticationEntryPoint {

    private final SecurityAuditService securityAuditService;
    private final SecurityErrorWriter securityErrorWriter;

    public SecurityAuthenticationEntryPoint(
            SecurityAuditService securityAuditService,
            SecurityErrorWriter securityErrorWriter) {

        this.securityAuditService = securityAuditService;
        this.securityErrorWriter = securityErrorWriter;
    }

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException)
            throws IOException, ServletException {

        String authorization =
                request.getHeader("Authorization");

        boolean contieneBearer =
                authorization != null
                && authorization.regionMatches(
                        true, 0, "Bearer ", 0, 7
                );

        TipoEvento tipoEvento = contieneBearer
                ? TipoEvento.TOKEN_INVALIDO
                : TipoEvento.ACCESO_DENEGADO;

        String accion = contieneBearer
                ? "VALIDACION_TOKEN"
                : "AUTENTICACION_REQUERIDA";

        securityAuditService.registrarIncidente(
                tipoEvento,
                accion,
                request
        );

        response.setHeader(
                "WWW-Authenticate",
                "Bearer"
        );

        securityErrorWriter.escribir(
                request,
                response,
                HttpStatus.UNAUTHORIZED,
                "Autenticacion requerida o credenciales invalidas."
        );
    }
}