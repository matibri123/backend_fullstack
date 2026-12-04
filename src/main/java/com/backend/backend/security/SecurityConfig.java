package com.backend.backend.security;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final CustomAuthenticationEntryPoint authenticationEntryPoint;
    private final CustomAccessDeniedHandler accessDeniedHandler;

    public SecurityConfig(
            JwtAuthenticationFilter jwtAuthenticationFilter,
            CustomAuthenticationEntryPoint authenticationEntryPoint,
            CustomAccessDeniedHandler accessDeniedHandler) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.authenticationEntryPoint = authenticationEntryPoint;
        this.accessDeniedHandler = accessDeniedHandler;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // Permitir conexion con el frontend React
            .cors(Customizer.withDefaults())

            // Desactivar CSRF para API REST stateless con JWT
            .csrf(AbstractHttpConfigurer::disable)

            // No utilizar sesiones del servidor
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )

            // Manejo explicito de errores 401 y 403 en formato JSON
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(authenticationEntryPoint)
                .accessDeniedHandler(accessDeniedHandler)
            )

            // Configuracion de permisos por endpoint y rol
            .authorizeHttpRequests(auth -> auth

                // Permitir procesamiento interno de errores
                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()

                // Endpoints publicos de autenticacion
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/v1/auth/registro",
                    "/api/v1/auth/login",
                    "/api/v1/auth/refresh"
                ).permitAll()

                // Documentacion Swagger / OpenAPI
                .requestMatchers(
                    "/swagger-ui/**",
                    "/swagger-ui.html",
                    "/v3/api-docs/**"
                ).permitAll()

                // Categorias: lectura publica, escritura solo ADMIN
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/v1/categorias",
                    "/api/v1/categorias/**"
                ).permitAll()
                .requestMatchers(
                    "/api/v1/categorias",
                    "/api/v1/categorias/**"
                ).hasRole("ADMIN")

                // Productos: lectura publica (catalogo), escritura solo ADMIN
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/v1/productos",
                    "/api/v1/productos/**"
                ).permitAll()
                .requestMatchers(
                    "/api/v1/productos",
                    "/api/v1/productos/**"
                ).hasRole("ADMIN")

                // Boletas / Ordenes
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/v1/boletas"
                ).hasAnyRole("CLIENTE", "ADMIN")
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/v1/boletas/mis-boletas"
                ).authenticated()
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/v1/boletas/reporte"
                ).hasAnyRole("ADMIN", "VENDEDOR")
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/v1/boletas"
                ).hasAnyRole("ADMIN", "VENDEDOR")
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/v1/boletas/*"
                ).hasAnyRole("ADMIN", "VENDEDOR", "CLIENTE")
                .requestMatchers(
                    "/api/v1/boletas/**"
                ).hasRole("ADMIN")

                // Usuarios: perfil propio autenticado, administracion solo ADMIN
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/v1/usuarios/me"
                ).authenticated()
                .requestMatchers(
                    "/api/v1/usuarios",
                    "/api/v1/usuarios/**"
                ).hasRole("ADMIN")

                // Cualquier otra peticion requiere autenticacion
                .anyRequest().authenticated()
            )

            // Filtro de autenticacion JWT antes del filtro de usuario/clave
            .addFilterBefore(
                jwtAuthenticationFilter,
                UsernamePasswordAuthenticationFilter.class
            );

        return http.build();
    }
}