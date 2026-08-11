package com.bankvoiceagent.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI bankVoiceAgentOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Holos API")
                        .version("0.1.0")
                        .description("Core backend APIs for a real-time AI voice-agent platform.")
                        .contact(new Contact().name("Holos"))
                        .license(new License().name("Private demo project")));
    }
}
