package com.enterprisehub.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI enterpriseHubOpenApi() {
        return new OpenAPI().info(new Info()
                .title("EnterpriseHub API")
                .version("v1")
                .description("Enterprise business collaboration and intelligent operations platform"));
    }
}

