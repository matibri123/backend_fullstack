package com.modaexpress.devoluciones.config;

import com.modaexpress.devoluciones.security.SecurityErrorHandler;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationConverter converter,
            SecurityErrorHandler errorHandler)
            throws Exception {

        http

            .cors(Customizer.withDefaults())

            .cors(org.springframework.security.config.Customizer.withDefaults())

            .csrf(csrf -> csrf.disable())

            .csrf(AbstractHttpConfigurer::disable)

            .formLogin(AbstractHttpConfigurer::disable)

            .httpBasic(AbstractHttpConfigurer::disable)

            .requestCache(AbstractHttpConfigurer::disable)

            .logout(AbstractHttpConfigurer::disable)

            .sessionManagement(session ->
                session.sessionCreationPolicy(
                    SessionCreationPolicy.STATELESS
                )
            )

            .exceptionHandling(errors -> errors

                .authenticationEntryPoint(
                    errorHandler
                )

                .accessDeniedHandler(
                    errorHandler
                )
            )

            .authorizeHttpRequests(auth -> auth

                .requestMatchers(
                    "/swagger-ui.html",
                    "/swagger-ui/**",
                    "/v3/api-docs/**",
                    "/actuator/health"
                ).permitAll()

                .requestMatchers(
                    "/api/v1/devoluciones",
                    "/api/v1/devoluciones/**"
                ).hasAnyRole("ADMIN", "CLIENTE")

                .anyRequest().denyAll()
            )

            .oauth2ResourceServer(oauth -> oauth

                .authenticationEntryPoint(
                    errorHandler
                )

                .accessDeniedHandler(
                    errorHandler
                )

                .jwt(jwt -> jwt

                    .jwtAuthenticationConverter(
                        converter
                    )
                )
            );

        return http.build();
    }
}
