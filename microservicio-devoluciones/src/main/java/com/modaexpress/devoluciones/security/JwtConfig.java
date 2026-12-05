package com.modaexpress.devoluciones.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;

import javax.crypto.spec.SecretKeySpec;

import java.util.Base64;
import java.util.Set;

@Configuration
public class JwtConfig {

    @Value("${devoluciones.jwt.secret}")
    private String secreto;

    private static final Set<String> ROLES_PERMITIDOS =
        Set.of(
            "ROLE_ADMIN",
            "ROLE_CLIENTE",
            "ROLE_VENDEDOR"
        );

    @Bean
    public JwtDecoder jwtDecoder() {

        if (secreto == null || secreto.isBlank()) {
            throw new IllegalStateException(
                "La propiedad devoluciones.jwt.secret no puede estar vacia"
            );
        }

        byte[] clave;

        try {
            clave = Base64.getDecoder().decode(secreto);
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException(
                "La clave JWT debe estar codificada en Base64"
            );
        }

        if (clave.length < 32) {
            throw new IllegalStateException(
                "La clave JWT debe tener al menos 256 bits"
            );
        }

        MacAlgorithm algoritmo;
        String algoritmoJava;

        if (clave.length >= 64) {
            algoritmo = MacAlgorithm.HS512;
            algoritmoJava = "HmacSHA512";
        } else if (clave.length >= 48) {
            algoritmo = MacAlgorithm.HS384;
            algoritmoJava = "HmacSHA384";
        } else {
            algoritmo = MacAlgorithm.HS256;
            algoritmoJava = "HmacSHA256";
        }

        SecretKeySpec secretKey =
            new SecretKeySpec(clave, algoritmoJava);

        NimbusJwtDecoder decoder =
            NimbusJwtDecoder.withSecretKey(secretKey)
                .macAlgorithm(algoritmo)
                .build();

        decoder.setJwtValidator(
            new DelegatingOAuth2TokenValidator<Jwt>(
                JwtValidators.createDefault(),
                this::validarClaims
            )
        );

        return decoder;
    }

    private OAuth2TokenValidatorResult validarClaims(Jwt jwt) {

        Object tipo = jwt.getClaims().get("tipo");
        Object rawRol = jwt.getClaims().get("rol") != null
                ? jwt.getClaims().get("rol")
                : jwt.getClaims().get("role");

        boolean rolValido = false;
        if (rawRol instanceof String rolStr && !rolStr.isBlank()) {
            String rolNormalizado = rolStr.trim().toUpperCase();
            if (!rolNormalizado.startsWith("ROLE_")) {
                rolNormalizado = "ROLE_" + rolNormalizado;
            }
            rolValido = ROLES_PERMITIDOS.contains(rolNormalizado);
        }

        boolean tipoValido = (tipo == null) || "access".equalsIgnoreCase(tipo.toString());

        if (jwt.getSubject() == null
                || jwt.getSubject().isBlank()
                || jwt.getSubject().length() > 254
                || jwt.getExpiresAt() == null
                || !tipoValido
                || !rolValido) {

            return OAuth2TokenValidatorResult.failure(
                new OAuth2Error(
                    "invalid_token",
                    "Token no valido para devoluciones",
                    null
                )
            );
        }

        return OAuth2TokenValidatorResult.success();
    }
}