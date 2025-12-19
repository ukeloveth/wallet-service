package com.example.assessment.configurations;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger/OpenAPI configuration for API documentation
 * Access documentation at: http://localhost:8080/swagger-ui/index.html
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "Wallet Service API",
                version = "1.0.0",
                description = """
                        Production-ready Wallet Service with the following features:
                        
                        • Atomic transactions with ACID compliance
                        • Idempotency support to prevent duplicate transactions
                        • Pessimistic locking for concurrent safety
                        • Money stored in minor units (kobo/cents)
                        • Transfer operations between wallets
                        • Comprehensive error handling
                        
                        Technical Stack: Spring Boot 3.2.1, PostgreSQL, JPA/Hibernate
                        """,
                contact = @Contact(
                        name = "Loveth Ifunanya Ukeachusim",
                        email = "ukeloveth247@gmail.com",
                        url = "https://github.com/ukeloveth/wallet-service"
                )
        ),
        servers = {
                @Server(
                        url = "/",
                        description = "Default Server URL"
                ),
                @Server(
                        url = "http://localhost:8080",
                        description = "Local Development Server"
                )
        }
)
public class SwaggerConfiguration {
}