package com.vlu.freelance.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                // Tài liệu Swagger UI & API Docs
                .requestMatchers(
                    "/swagger-ui.html",
                    "/swagger-ui/**",
                    "/v3/api-docs/**",
                    "/v3/api-docs.yaml"
                ).permitAll()
                // Giao diện tĩnh Web UI
                .requestMatchers("/", "/index.html", "/favicon.ico", "/*.js", "/*.css").permitAll()
                // Module xác thực công khai
                .requestMatchers("/api/v1/auth/**").permitAll()
                // Danh mục công khai
                .requestMatchers("/api/v1/categories/**", "/api/v1/locations/**").permitAll()
                // API công việc, ứng tuyển, hồ sơ, đánh giá, thông báo và quản trị (kiểm thử & demo)
                .requestMatchers(
                    "/api/v1/jobs/**",
                    "/api/v1/applications/**",
                    "/api/v1/profiles/**",
                    "/api/v1/reviews/**",
                    "/api/v1/notifications/**",
                    "/api/v1/admin/**"
                ).permitAll()
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
