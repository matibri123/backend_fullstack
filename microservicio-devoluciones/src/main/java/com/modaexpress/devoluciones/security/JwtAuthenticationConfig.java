package com.modaexpress.devoluciones.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

import java.util.List;
import java.util.Set;

@Configuration
public class JwtAuthenticationConfig {

    private static final Set<String> ROLES_PERMITIDOS = Set.of(
        "ROLE_ADMIN",
        "ROLE_CLIENTE",
        "ROLE_VENDEDOR"
    );

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {

        JwtAuthenticationConverter converter =
            new JwtAuthenticationConverter();

        converter.setPrincipalClaimName("sub");

        converter.setJwtGrantedAuthoritiesConverter(jwt -> {

            String rawRol = jwt.getClaimAsString("rol");
            if (rawRol == null || rawRol.isBlank()) {
                rawRol = jwt.getClaimAsString("role");
            }

            if (rawRol != null && !rawRol.isBlank()) {
                String rolNormalizado = rawRol.trim().toUpperCase();
                if (!rolNormalizado.startsWith("ROLE_")) {
                    rolNormalizado = "ROLE_" + rolNormalizado;
                }

                if (ROLES_PERMITIDOS.contains(rolNormalizado)) {
                    return List.of(
                        new SimpleGrantedAuthority(rolNormalizado)
                    );
                }
            }

            return List.of();
        });

        return converter;
    }
}