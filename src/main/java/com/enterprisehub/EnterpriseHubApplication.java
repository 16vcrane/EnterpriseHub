package com.enterprisehub;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableAsync
@EnableScheduling
@EnableMethodSecurity
@ConfigurationPropertiesScan
@SpringBootApplication
public class EnterpriseHubApplication {

    public static void main(String[] args) {
        SpringApplication.run(EnterpriseHubApplication.class, args);
    }
}
