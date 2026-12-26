package com.parallaxa.api.security;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

/**
 * Spring Security configuration for the versioned Parallaxa API.
 *
 * <p>Public paths:
 * <ul>
 *   <li>/api/{v1,v2}/auth/** — authentication (login, register, password reset)</li>
 *   <li>/api/{v1,v2}/health — health probes</li>
 *   <li>/api/{v1,v2}/posts — public read-only feed</li>
 *   <li>/api/{v1,v2}/explore — public read-only explore</li>
 *   <li>/api/{v1,v2}/search — public read-only search</li>
 *   <li>/api/{v1,v2}/posts/{postId} — public read-only post detail</li>
 *   <li>/api/{v1,v2}/users/{userId} — public read-only user profile</li>
 *   <li>/uploads/**, /public/**, static assets — frontend/static assets</li>
 * </ul>
 *
 * All other requests require authentication.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
@RequiredArgsConstructor
public class SecurityConfiguration {

    private final JwtAuthenticationFilter jwtAuthFilter;
    private final AuthenticationProvider authenticationProvider;
    private final LoginRateLimitFilter loginRateLimitFilter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, authException) -> {
                            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            response.setContentType("application/json;charset=UTF-8");
                            String path = request.getRequestURI();
                            String escapedPath = path != null ? path.replace("\"", "\\\"") : "";
                            response.getWriter().write(
                                    "{\"success\":false,\"code\":401,\"message\":\"Authentication required.\",\"path\":\"" + escapedPath + "\"}"
                            );
                        })
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            response.setContentType("application/json;charset=UTF-8");
                            String path = request.getRequestURI();
                            String escapedPath = path != null ? path.replace("\"", "\\\"") : "";
                            response.getWriter().write(
                                    "{\"success\":false,\"code\":403,\"message\":\"You do not have permission to perform this action.\",\"path\":\"" + escapedPath + "\"}"
                            );
                        })
                )
                .authorizeHttpRequests(auth -> auth
                        // Authenticated auth endpoints (must precede /api/v*/auth/** permitAll)
                        .requestMatchers(
                                "/api/v1/auth/me",
                                "/api/v2/auth/me",
                                "/api/v1/auth/2fa/setup",
                                "/api/v1/auth/2fa/enable",
                                "/api/v1/auth/2fa/disable",
                                "/api/v2/auth/2fa/setup",
                                "/api/v2/auth/2fa/enable",
                                "/api/v2/auth/2fa/disable"
                        ).authenticated()
                        // Public authentication endpoints
                        .requestMatchers("/api/v1/auth/**", "/api/v2/auth/**").permitAll()
                        // Pre-registration AI helper endpoints
                        .requestMatchers("/api/v1/registration/**").permitAll()
                        // Health probes
                        .requestMatchers(
                                "/api/health",
                                "/api/healthz",
                                "/api/v1/health",
                                "/api/v1/healthz",
                                "/api/v2/health",
                                "/api/v2/healthz",
                                "/actuator/health",
                                "/actuator/health/**"
                        ).permitAll()
                        // OpenAPI docs
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        // Static assets (frontend)
                        .requestMatchers(
                                "/uploads/**",
                                "/public/**",
                                "/",
                                "/index.html",
                                "/static/**",
                                "/manifest.json",
                                "/favicon.png",
                                "/icons/**",
                                "/assets/**",
                                "/*.js",
                                "/*.css"
                        ).permitAll()
                        // Authenticated specific GET endpoints (must precede {postId} / {userId} wildcards)
                        .requestMatchers(HttpMethod.GET,
                                "/api/v1/posts/saved",
                                "/api/v2/posts/saved",
                                "/api/v1/posts/following",
                                "/api/v2/posts/following",
                                "/api/v1/users/me",
                                "/api/v2/users/me"
                        ).authenticated()
                        .requestMatchers("/api/v1/users/me/**", "/api/v2/users/me/**").authenticated()
                        // Public read-only endpoints (GET only)
                        .requestMatchers(HttpMethod.GET,
                                "/api/v1/feed",
                                "/api/v2/feed",
                                "/api/v1/explore",
                                "/api/v2/explore",
                                "/api/v1/search",
                                "/api/v1/search/**",
                                "/api/v2/search",
                                "/api/v2/search/**",
                                "/api/v1/posts",
                                "/api/v2/posts",
                                "/api/v1/posts/explore",
                                "/api/v2/posts/explore",
                                "/api/v1/posts/users/*",
                                "/api/v2/posts/users/*",
                                "/api/v1/posts/*",
                                "/api/v2/posts/*",
                                "/api/v1/posts/*/replies",
                                "/api/v2/posts/*/replies",
                                "/api/v1/users/*",
                                "/api/v2/users/*",
                                "/api/v1/users/*/posts",
                                "/api/v2/users/*/posts",
                                "/api/v1/users/*/followers",
                                "/api/v2/users/*/followers",
                                "/api/v1/users/*/following",
                                "/api/v2/users/*/following"
                        ).permitAll()
                        // Authenticated API routes
                        .requestMatchers("/api/v1/posts/**", "/api/v2/posts/**").authenticated()
                        .requestMatchers("/api/v1/users/**", "/api/v2/users/**").authenticated()
                        .requestMatchers("/api/v1/messages/**", "/api/v2/messages/**").authenticated()
                        .requestMatchers("/api/v1/conversations/**", "/api/v2/conversations/**").authenticated()
                        .requestMatchers("/api/v1/notifications/**", "/api/v2/notifications/**").authenticated()
                        .requestMatchers("/api/v1/uploads/**", "/api/v2/uploads/**").authenticated()
                        .requestMatchers("/api/v1/bookmarks/**", "/api/v2/bookmarks/**").authenticated()
                        .requestMatchers("/api/v1/create-post", "/api/v2/create-post").authenticated()
                        .requestMatchers("/api/stories/**", "/api/v1/stories/**", "/api/v2/stories/**").authenticated()
                        .requestMatchers("/api/v1/face/**").authenticated()
                        .requestMatchers("/api/v1/admin/**", "/api/v2/admin/**").hasRole("ADMIN")
                        // Everything else requires authentication
                        .anyRequest().authenticated()
                )
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                .authenticationProvider(authenticationProvider)
                .addFilterBefore(loginRateLimitFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(List.of(
                "https://*.replit.dev",
                "https://*.replit.app",
                "https://*.expo.dev",
                "https://*.onrender.com",
                "https://parallaxa-app.vercel.app",
                "http://localhost:*",
                "http://10.0.2.2:*"
        ));
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(Arrays.asList("Authorization", "Content-Type", "Accept"));
        configuration.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
