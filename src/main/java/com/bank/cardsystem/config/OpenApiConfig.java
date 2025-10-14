package com.bank.cardsystem.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI cardSystemOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Card System API")
                        .description("API для управления банковскими картами и пользователями")
                        .version("1.0.0"));
    }
}