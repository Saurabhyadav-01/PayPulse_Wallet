package com.saurabh.paypulse_backend.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.*;

import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI payPulseApi() {
        return new OpenAPI()
                .info(
                        new Info()
                                .title("PayPulse Lite")
                                .version("v1")
                                .description(
                                        "Simulated INR. Use one Idempotency-Key per money operation"
                                            + " and reuse it for retries."))
                .components(
                        new Components()
                                .addSecuritySchemes(
                                        "access",
                                        new SecurityScheme()
                                                .type(SecurityScheme.Type.HTTP)
                                                .scheme("bearer")
                                                .bearerFormat("JWT"))
                                .addSecuritySchemes(
                                        "merchantKey",
                                        new SecurityScheme()
                                                .type(SecurityScheme.Type.APIKEY)
                                                .in(SecurityScheme.In.HEADER)
                                                .name("X-Merchant-Key")));
    }

    @Bean
    public OpenApiCustomizer operationAuth() {
        return api ->
                api.getPaths()
                        .forEach(
                                (path, item) -> {
                                    if (path.matches("/api/v1/auth/(login|refresh|logout)")) {
                                        item.getPost().addParametersItem(
                                                new io.swagger.v3.oas.models.parameters.HeaderParameter()
                                                        .name("X-CSRF-TOKEN").required(true)
                                                        .description("Use token from GET /api/v1/auth/csrf in the same browser.")
                                                        .schema(new io.swagger.v3.oas.models.media.StringSchema()));
                                        return;
                                    }
                                    if (path.matches(
                                            "/api/v1/(accounts/register|auth/(register|csrf))"))
                                        return;
                                    String name =
                                            path.matches("/api/v1/(orders|payments|refunds)(/.*)?")
                                                    ? "merchantKey"
                                                    : "access";
                                    item.readOperations()
                                            .forEach(
                                                    op ->
                                                            op.setSecurity(
                                                                    List.of(
                                                                            new SecurityRequirement()
                                                                                    .addList(
                                                                                            name))));
                                });
    }
}
