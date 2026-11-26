package com.smartbilling.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Collections;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI smartBillingOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Smart Billing API")
                        .version("1.0")
                        .description("Products, billing, stock and sales reports"))
                .components(new Components()
                        .addSecuritySchemes(
                                "bearerAuth",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                        ))
                .addSecurityItem(
                        new SecurityRequirement().addList("bearerAuth")
                );
    }

    @Bean
    public OpenApiCustomizer publicEndpointsWithoutToken() {
        return openApi -> {
            if (openApi.getPaths() == null) {
                return;
            }

            var login = openApi.getPaths().get("/api/auth/login");
            if (login != null && login.getPost() != null) {
                login.getPost().setSecurity(Collections.emptyList());
            }

            var health = openApi.getPaths().get("/api/health");
            if (health != null && health.getGet() != null) {
                health.getGet().setSecurity(Collections.emptyList());
            }
        };
    }
}