package com.selassies.table.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

/**
 * The API's title and server. The server is fixed so the spec served by a running app and the
 * copy in docs/openapi.json are the same document.
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(title = "Selassie's Table Reservations API", version = "1.0",
                description = "Tables, legacy reservations and retry-safe bookings. Every"
                        + " error has the ApiError shape."),
        servers = @Server(url = "http://localhost:8080", description = "Local run"))
public class OpenApiConfig {
}
