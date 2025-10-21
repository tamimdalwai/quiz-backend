// src/main/java/com/quizplatform/quiz/config/SecurityConfig.java
package com.quizplatform.quiz.config;

import com.quizplatform.quiz.security.JwtAuthenticationFilter;
import com.quizplatform.quiz.security.RestAuthEntryPoint;
import com.quizplatform.quiz.security.RestAccessDeniedHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfigurationSource;

@RequiredArgsConstructor
@Configuration
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtFilter;
    private final RestAuthEntryPoint authEntryPoint;
    private final RestAccessDeniedHandler accessDeniedHandler;
    private final CorsConfigurationSource corsConfigurationSource;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .csrf(csrf -> csrf.disable())
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .logout(logout -> logout.disable())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(authEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler)
                )
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health", "/api/ping").permitAll()
                        .requestMatchers("/api/auth/login").permitAll()
                        .requestMatchers("/api/auth/register").permitAll()
                        .requestMatchers("/api/auth/departments").permitAll()

                        // Keep these open during development; restrict later when /api/auth is added
                        .requestMatchers(HttpMethod.GET, "/api/users").hasAnyRole("TEACHER","ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/users").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/categories/**").hasAnyRole("STUDENT","TEACHER","ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/categories/**").hasAnyRole("TEACHER","ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/categories/**").hasAnyRole("TEACHER","ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/categories/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/quizzes/**").hasAnyRole("STUDENT","TEACHER","ADMIN")
                        .requestMatchers(HttpMethod.GET,"/api/manage/quizzes/**").hasAnyRole("TEACHER","ADMIN")
                        .requestMatchers(HttpMethod.POST,"/api/manage/quizzes/**").hasAnyRole("TEACHER","ADMIN")
                        .requestMatchers(HttpMethod.PATCH,"/api/manage/quizzes/**").hasAnyRole("TEACHER","ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/manage/quizzes/**").hasAnyRole("TEACHER","ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/leaderboard/**").hasAnyRole("TEACHER","ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/attempts/start/**").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.POST, "/api/attempts/*/submit").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.GET, "/api//api/student/quizzes/**").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.GET,  "/api/attempts/*").hasAnyRole("STUDENT","TEACHER","ADMIN")
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")

                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
