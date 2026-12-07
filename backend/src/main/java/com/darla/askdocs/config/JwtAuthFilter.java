package com.darla.askdocs.config;

import com.darla.askdocs.dto.common.ApiResponse;
import com.darla.askdocs.enums.ErrorCode;
import com.darla.askdocs.service.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

import static com.darla.askdocs.dto.common.AppConstants.AUTH_HEADER;
import static com.darla.askdocs.dto.common.AppConstants.BEARER_PREFIX;
import static org.springframework.security.core.context.SecurityContextHolder.getContext;

@Slf4j
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final ObjectMapper objectMapper;

    public JwtAuthFilter(JwtService jwtService, ObjectMapper objectMapper) {
        this.jwtService = jwtService;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        final String authHeader = request.getHeader(AUTH_HEADER);
        final String jwt;
        final String username;

        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            filterChain.doFilter(request, response);
            return;
        }

        jwt = jwtService.getTokenCode(authHeader);

        try {
            username = jwtService.extractUsername(jwt);

            if (username != null && getContext().getAuthentication() == null) {

                if (jwtService.isTokenNotExpired(jwt)) {
                    List<SimpleGrantedAuthority> authorities = jwtService.extractAuthorities(jwt);
                    UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                            username,
                            null,
                            authorities
                    );
                    authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    getContext().setAuthentication(authToken);
                    System.out.println("Granted Authorities: " + getContext().getAuthentication().getAuthorities());

                }
            }
            filterChain.doFilter(request, response);

        } catch (ExpiredJwtException ex) {
            log.warn("JWT Token is expired for request {}: {}", request.getRequestURI(), ex.getMessage());
            handleException(response, ErrorCode.SESSION_EXPIRED, "Your session has expired. Please log in again.");
        } catch (JwtException ex) {
            log.warn("Invalid JWT token for request {}: {}", request.getRequestURI(), ex.getMessage());
            handleException(response, ErrorCode.INVALID_TOKEN, "Invalid token provided.");
        }

    }

    private void handleException(HttpServletResponse response, ErrorCode errorCode, String message) throws IOException {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);

        ApiResponse<Void> apiResponse = ApiResponse.error(errorCode, message);
        objectMapper.writeValue(response.getOutputStream(), apiResponse);
    }
}
