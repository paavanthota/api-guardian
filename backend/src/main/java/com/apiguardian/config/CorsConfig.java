package com.apiguardian.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Arrays;

@Configuration
public class CorsConfig implements WebMvcConfigurer {

    @Value("${app.cors.allowed-origins:http://localhost:5173,http://127.0.0.1:5173,http://localhost:5174,http://127.0.0.1:5174,http://localhost:5175,http://127.0.0.1:5175,http://localhost:3000,http://127.0.0.1:3000,https://api-guardian-tawny.vercel.app}")
    private String allowedOriginsConfig;

    @Value("${app.cors.allowed-origin-patterns:https://*.vercel.app}")
    private String allowedOriginPatternsConfig;

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        String[] origins = Arrays.stream(allowedOriginsConfig.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toArray(String[]::new);

        String[] patterns = Arrays.stream(allowedOriginPatternsConfig.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toArray(String[]::new);

        var mapping = registry.addMapping("/**")
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS", "HEAD")
                .allowedHeaders("*")
                .exposedHeaders("X-Total-Count", "Content-Disposition")
                .allowCredentials(true)
                .maxAge(3600);

        if (patterns.length > 0 && origins.length > 0) {
            String[] combined = new String[origins.length + patterns.length];
            System.arraycopy(origins, 0, combined, 0, origins.length);
            System.arraycopy(patterns, 0, combined, origins.length, patterns.length);
            mapping.allowedOriginPatterns(combined);
        } else if (patterns.length > 0) {
            mapping.allowedOriginPatterns(patterns);
        } else if (origins.length > 0) {
            mapping.allowedOrigins(origins);
        }
    }
}
