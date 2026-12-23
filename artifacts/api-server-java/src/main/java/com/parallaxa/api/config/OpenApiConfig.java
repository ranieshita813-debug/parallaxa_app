package com.parallaxa.api.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * OpenAPI 3 (Swagger) configuration.
 * Provides interactive API documentation at /swagger-ui.html and
 * machine-readable docs at /v3/api-docs.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Parallaxa API")
                        .version("2.0")
                        .description("""
                                Parallaxa social API — personal-scale, large-scale ready.

                                Versioning:
                                - /api/v1 — stable (deprecated, sunset TBD)
                                - /api/v2 — current recommended version

                                Authentication: Bearer JWT in Authorization header.
                                """)
                        .license(new License().name("MIT").url("https://opensource.org/licenses/MIT")))
                .servers(List.of(
                        new Server().url("https://parallaxa-app.vercel.app/api/v2").description("Production (v2)"),
                        new Server().url("http://localhost:8080/api/v2").description("Local development (v2)"),
                        new Server().url("http://localhost:8080/api/v1").description("Local development (v1, legacy)"))
                )
                .tags(List.of(
                        new Tag().name("auth").description("Authentication & account management"),
                        new Tag().name("users").description("User profiles & social graph"),
                        new Tag().name("posts").description("Posts, likes, saves"),
                        new Tag().name("messaging").description("Direct messages & conversations"),
                        new Tag().name("notifications").description("Notifications & activity feed"),
                        new Tag().name("search").description("Global search"),
                        new Tag().name("admin").description("Administrative operations"),
                        new Tag().name("health").description("Health & readiness probes")
                ));
    }
}
