package com.legacyloop.auth.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI authServiceOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("LegacyLoop - Auth Service API")
                        .version("1.0.0")
                        .description("""
                                Registration, OTP verification, login, refresh-token rotation, logout,
                                RBAC and the premium flag. All routes are reached through the gateway
                                on port 8080.
                                """)
                        .contact(new Contact().name("LegacyLoop Platform")))
                .servers(List.of(
                        new Server().url("http://localhost:8080").description("Gateway"),
                        new Server().url("http://localhost:8081").description("Direct (development only)")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}
