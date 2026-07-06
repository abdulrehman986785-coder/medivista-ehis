package com.medivista.ehis;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Medivista Enterprise Hospital Information System — primary Spring Boot entry point.
 * Integrates clinical modules, binary clinical package parsers, and administrative services.
 */
@SpringBootApplication(scanBasePackages = "com.medivista.ehis")
@EnableAsync
public class EhisApplication {

    public static void main(String[] args) {
        SpringApplication.run(EhisApplication.class, args);
    }

}
