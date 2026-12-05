package com.modaexpress.auditoria.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.DateTimeSchema;

import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI auditoriaOpenAPI() {

        return new OpenAPI()

                .info(new Info()
                        .title("ModaExpress - Auditoria y Seguridad")
                        .version("1.0.0")
                        .description(
                            """
                            Microservicio independiente de auditoria
                            y seguridad de ModaExpress.

                            Funcionalidades:
                            - Registro de eventos.
                            - Deteccion de posibles ataques de fuerza bruta.
                            - Gestion de alertas de seguridad.
                            - Estadisticas de auditoria.
                            - Autenticacion mediante JWT.
                            - Autenticacion entre microservicios mediante API Key.
                            """
                        )
                        .contact(new Contact()
                                .name("Equipo ModaExpress - Duoc UC")
                        )
                )

                .components(new Components()

                        .addSecuritySchemes(
                                "bearerAuth",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                        )

                        .addSecuritySchemes(
                                "serviceName",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.APIKEY)
                                        .in(SecurityScheme.In.HEADER)
                                        .name("X-Service-Name")
                        )

                        .addSecuritySchemes(
                                "apiKeyAuth",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.APIKEY)
                                        .in(SecurityScheme.In.HEADER)
                                        .name("X-API-Key")
                        )
                );
    }

    @Bean
    public OpenApiCustomizer personalizarAuditoriaOpenAPI() {

        return openApi -> {

            ObjectSchema errorSchema = new ObjectSchema();

            errorSchema.addProperty(
                "timestamp",
                new DateTimeSchema()
            );

            errorSchema.addProperty(
                "status",
                new IntegerSchema()
            );

            errorSchema.addProperty(
                "error",
                new StringSchema()
            );

            errorSchema.addProperty(
                "mensaje",
                new StringSchema()
            );

            errorSchema.addProperty(
                "ruta",
                new StringSchema()
            );

            errorSchema.addProperty(
                "detalles",
                new ObjectSchema()
                    .additionalProperties(new StringSchema())
            );

            openApi.getComponents()
                .addSchemas("ErrorResponse", errorSchema);

            if (openApi.getPaths() == null) {
                return;
            }

            var eventos = openApi.getPaths()
                .get("/api/v1/auditoria/eventos");

            if (eventos != null && eventos.getPost() != null) {

                SecurityRequirement seguridadServicio =
                    new SecurityRequirement()
                        .addList("serviceName")
                        .addList("apiKeyAuth");

                eventos.getPost().setSecurity(
                    List.of(seguridadServicio)
                );
            }

            openApi.getPaths().forEach((ruta, pathItem) -> {

                if (!ruta.startsWith("/api/v1/auditoria")) {
                    return;
                }

                pathItem.readOperations().forEach(operacion -> {

                    if (operacion.getResponses() == null) {
                        return;
                    }

                    operacion.getResponses().forEach(
                        (codigo, respuesta) -> {

                            if (codigo.startsWith("4")
                                    || codigo.startsWith("5")) {

                                respuesta.setContent(
                                    new Content()
                                        .addMediaType(
                                            "application/json",
                                            new MediaType()
                                                .schema(
                                                    new Schema<>()
                                                        .$ref(
                                                            "#/components/schemas/ErrorResponse"
                                                        )
                                                )
                                        )
                                );
                            }
                        }
                    );
                });
            });
        };
    }
}