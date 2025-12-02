package com.admanager;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * AdManager - A comprehensive advertising management platform
 * 
 * @author AdManager Team
 * @version 2.0.0
 */
@SpringBootApplication
@EnableJpaAuditing
public class AdManagerApplication {

    public static void main(String[] args) {
        SpringApplication.run(AdManagerApplication.class, args);
        System.out.println("🚀 AdManager started successfully!");
        System.out.println("📱 Access the application at: http://localhost:8080");
        System.out.println("🔍 Health check at: http://localhost:8080/actuator/health");
        System.out.println("🗄️ H2 Console at: http://localhost:8080/h2-console");
    }
}
