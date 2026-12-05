package com.modaexpress.auditoria.security;

import com.modaexpress.auditoria.model.TipoEvento;
import com.modaexpress.auditoria.service.SecurityAuditService;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Set;

public class ServicioAuthenticationFilter
        extends OncePerRequestFilter {

    private final Environment environment;
    private final SecurityAuditService securityAuditService;
    private final SecurityErrorWriter securityErrorWriter;

    private static final Set<String> SERVICIOS_PERMITIDOS =
            Set.of(
                "backend-fullstack",
                "api-gateway",
                "microservicio-pagos",
                "microservicio-inventario",
                "microservicio-envios",
                "microservicio-carrito"
            );

    public ServicioAuthenticationFilter(
            Environment environment,
            SecurityAuditService securityAuditService,
            SecurityErrorWriter securityErrorWriter) {

        this.environment = environment;
        this.securityAuditService = securityAuditService;
        this.securityErrorWriter = securityErrorWriter;
    }

    @Override
    protected boolean shouldNotFilter(
            HttpServletRequest request) {

        return !(
            "POST".equalsIgnoreCase(request.getMethod())
            &&
            "/api/v1/auditoria/eventos"
                .equals(request.getServletPath())
        );
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String nombreServicio =
                request.getHeader("X-Service-Name");

        String apiKey =
                request.getHeader("X-API-Key");

        if (nombreServicio == null
                || apiKey == null
                || apiKey.isBlank()
                || !SERVICIOS_PERMITIDOS.contains(
                    nombreServicio
                )) {

            rechazarSolicitud(request, response);
            return;
        }

        String claveEsperada = environment.getProperty(
                "auditoria.servicios." + nombreServicio
        );

        if (claveEsperada == null
                || claveEsperada.isBlank()) {

            rechazarSolicitud(request, response);
            return;
        }

        boolean claveValida = MessageDigest.isEqual(
                claveEsperada.getBytes(
                    StandardCharsets.UTF_8
                ),
                apiKey.getBytes(
                    StandardCharsets.UTF_8
                )
        );

        if (!claveValida) {

            rechazarSolicitud(request, response);
            return;
        }

        UsernamePasswordAuthenticationToken autenticacion =
                new UsernamePasswordAuthenticationToken(
                    nombreServicio,
                    null,
                    List.of(
                        new SimpleGrantedAuthority(
                            "ROLE_SERVICIO"
                        )
                    )
                );

        SecurityContext contexto =
                SecurityContextHolder.createEmptyContext();

        contexto.setAuthentication(autenticacion);

        SecurityContextHolder.setContext(contexto);

        filterChain.doFilter(request, response);
    }

    private void rechazarSolicitud(
            HttpServletRequest request,
            HttpServletResponse response)
            throws IOException {

        SecurityContextHolder.clearContext();

        securityAuditService.registrarIncidente(
                TipoEvento.ACCESO_DENEGADO,
                "VALIDACION_API_KEY",
                request
        );

        securityErrorWriter.escribir(
                request,
                response,
                HttpStatus.UNAUTHORIZED,
                "Credenciales del microservicio invalidas."
        );
    }
}