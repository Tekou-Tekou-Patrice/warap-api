package com.app.KwataJob.Config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Paths;
import java.util.Arrays;

@Configuration
public class WebResourceConfig implements WebMvcConfigurer {
    private final String uploadDirectory;
    private final String[] allowedOrigins;

    public WebResourceConfig(
            @Value("${kwatajob.upload-dir:uploads}") String uploadDir,
            @Value("${kwatajob.cors.allowed-origins:http://localhost:*,http://127.0.0.1:*,http://10.0.2.2:*,http://10.152.88.175:*}")
            String allowedOrigins) {
        String dir = Paths.get(uploadDir).toAbsolutePath().normalize().toUri().toString();
        this.uploadDirectory = dir.endsWith("/") ? dir : dir + "/";
        this.allowedOrigins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .toArray(String[]::new);
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(uploadDirectory);
    }

    @Override
    public void addCorsMappings(org.springframework.web.servlet.config.annotation.CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOriginPatterns(allowedOrigins)
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(false);
    }
}
