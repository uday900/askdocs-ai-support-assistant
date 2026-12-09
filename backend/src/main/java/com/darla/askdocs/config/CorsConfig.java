package com.darla.askdocs.config;

import com.darla.askdocs.dto.common.ApiEndpoint;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

import static com.darla.askdocs.dto.common.ApiEndpoint.SEND_MESSAGE;

@Configuration
public class CorsConfig {

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration adminCors = new CorsConfiguration();
        adminCors.setAllowedOrigins(List.of("http://localhost:5173"));
        adminCors.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
        adminCors.setAllowedHeaders(List.of("*"));
        adminCors.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource delegate = new UrlBasedCorsConfigurationSource();
        delegate.registerCorsConfiguration("/**", adminCors);

        return request -> {
            if ((ApiEndpoint.CHAT + SEND_MESSAGE).equals(request.getServletPath())) {
                return null; // Handled dynamically by CompanyOriginFilter
            }
            return delegate.getCorsConfiguration(request);
        };
    }
}
