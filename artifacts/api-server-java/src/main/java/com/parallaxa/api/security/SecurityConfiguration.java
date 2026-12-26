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
                        .authenticationEntryPoint((request, response, authException) ->
                                response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized"))
                )
                .authorizeHttpRequests(auth -> auth
                        // Public authentication endpoints (all versions)
                        .requestMatchers("/api/{v1,v2}/auth/**").permitAll()
                        // Health
                        .requestMatchers("/api/{v1,v2}/health").permitAll()
                        .requestMatchers("/api/{v1,v2}/healthz").permitAll()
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
                        // Public read-only endpoints (all versions, GET only)
                        .requestMatchers(HttpMethod.GET, "/api/{v1,v2}/feed").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/{v1,v2}/explore").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/{v1,v2}/search**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/{v1,v2}/posts/{postId}").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/{v1,v2}/posts/{postId}/replies").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/{v1,v2}/users/{userId}").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/{v1,v2}/users/{userId}/posts").permitAll()
                        // Authenticated endpoints (all versions)
                        .requestMatchers(HttpMethod.GET, "/api/{v1,v2}/users/me").authenticated()
                        .requestMatchers("/api/{v1,v2}/users/me/**").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/{v1,v2}/posts/saved").authenticated()
                        .requestMatchers("/api/{v1,v2}/posts/**").authenticated()
                        .requestMatchers("/api/{v1,v2}/users/**").authenticated()
                        .requestMatchers("/api/{v1,v2}/messages/**").authenticated()
                        .requestMatchers("/api/{v1,v2}/conversations/**").authenticated()
                        .requestMatchers("/api/{v1,v2}/notifications/**").authenticated()
                        .requestMatchers("/api/{v1,v2}/bookmarks/**").authenticated()
                        .requestMatchers("/api/{v1,v2}/create-post").authenticated()
                        .requestMatchers("/api/{v1,v2}/admin/**").hasRole("ADMIN")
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
