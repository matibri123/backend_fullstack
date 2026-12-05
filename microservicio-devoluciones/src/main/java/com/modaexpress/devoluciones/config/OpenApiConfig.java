package com.modaexpress.devoluciones.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;

import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;

import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI devolucionesOpenApi() {

        String esquemaSeguridad = "bearerAuth";

        return new OpenAPI()

            .info(
                new Info()

                    .title(
                        "ModaExpress - Devoluciones y Reembolsos"
                    )

                    .version("1.0.0")

                    .description(
                        "API REST independiente para gestionar "
                        + "devoluciones, recepcion de productos, "
                        + "inspecciones, autorizacion de reembolsos, "
                        + "historial y estadisticas administrativas."
                    )

                    .contact(
                        new Contact()
                            .name("Equipo ModaExpress")
                    )
            )

            .components(
                new Components()

                    .addSecuritySchemes(
                        esquemaSeguridad,

                        new SecurityScheme()

                            .name(esquemaSeguridad)

                            .type(
                                SecurityScheme.Type.HTTP
                            )

                            .scheme("bearer")

                            .bearerFormat("JWT")
                    )
            )

            .addSecurityItem(
                new SecurityRequirement()
                    .addList(esquemaSeguridad)
            );
    }
}
