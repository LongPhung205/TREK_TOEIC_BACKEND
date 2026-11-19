package com.phungvanlong.trektoeic.security.config;

import com.phungvanlong.trektoeic.security.jwt.JwtAccessDeniedHandler;
import com.phungvanlong.trektoeic.security.jwt.JwtAuthenticationEntryPoint;
import com.phungvanlong.trektoeic.security.jwt.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Spring Security 6 stateless authentication configuration.
 */
@Configuration(proxyBeanMethods = false)
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;
    private final JwtAccessDeniedHandler jwtAccessDeniedHandler;

    @Value("${app.cors.allowed-origins:http://localhost:4200,http://localhost:8080}")
    private List<String> allowedOrigins;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(jwtAuthenticationEntryPoint)
                        .accessDeniedHandler(jwtAccessDeniedHandler)
                )
                .authorizeHttpRequests(authorize -> authorize
                        // 1. Authenticated user actions
                        .requestMatchers(
                                "/auth/me",
                                "/api/v1/auth/me",
                                "/enrollments/my",
                                "/api/v1/enrollments/my",
                                "/exam/my-attempts",
                                "/api/v1/exam/my-attempts",
                                "/api/exam/my-attempts",
                                "/exam/practice/start",
                                "/api/v1/exam/practice/start",
                                "/api/exam/practice/start",
                                "/exam/attempts/**",
                                "/api/v1/exam/attempts/**",
                                "/api/exam/attempts/**"
                        ).authenticated()
                        .requestMatchers(HttpMethod.POST,
                                "/enrollments",
                                "/api/v1/enrollments",
                                "/exam/tests/*/start",
                                "/api/v1/exam/tests/*/start",
                                "/api/exam/tests/*/start"
                        ).authenticated()

                        // 2. Public common endpoints
                        .requestMatchers(
                                "/auth/**",
                                "/api/v1/auth/**",
                                "/live/webhook",
                                "/api/v1/live/webhook",
                                "/payment/sepay/webhook",
                                "/api/v1/payment/sepay/webhook",
                                "/v3/api-docs/**",
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/actuator/**"
                        ).permitAll()
                        .requestMatchers(HttpMethod.POST,
                                "/enrollments/apply-voucher",
                                "/api/v1/enrollments/apply-voucher"
                        ).permitAll()
                        .requestMatchers(HttpMethod.GET,
                                "/payment/transactions/*/status",
                                "/api/v1/payment/transactions/*/status",
                                "/payment/enrollments/*/status",
                                "/api/v1/payment/enrollments/*/status",
                                "/payment/receipts/*",
                                "/api/v1/payment/receipts/*",
                                "/courses/**",
                                "/api/v1/courses/**",
                                "/enrollments/*",
                                "/api/v1/enrollments/*",
                                "/exam/tests",
                                "/api/v1/exam/tests",
                                "/api/exam/tests",
                                "/exam/tests/*",
                                "/api/v1/exam/tests/*",
                                "/api/exam/tests/*",
                                "/exam/series",
                                "/api/v1/exam/series",
                                "/api/exam/series",
                                "/exam/series/**",
                                "/api/v1/exam/series/**",
                                "/api/exam/series/**"
                        ).permitAll()
                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(allowedOrigins);
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-Requested-With", "Accept", "Origin"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
