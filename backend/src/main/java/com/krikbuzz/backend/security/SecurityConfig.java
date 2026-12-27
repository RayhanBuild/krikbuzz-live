
package com.krikbuzz.backend.security;

import com.krikbuzz.backend.repository.UserRepository;

import jakarta.servlet.DispatcherType;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.util.List;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService(
            UserRepository userRepository) {

        return email -> userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() ->
                        new org.springframework.security.core.userdetails
                                .UsernameNotFoundException("User not found"));
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration configuration)
            throws Exception {

        return configuration.getAuthenticationManager();
    }

    // REST API CORS configuration
    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${app.frontend.url:http://localhost:5173}")
            String frontendUrl) {

        CorsConfiguration configuration = new CorsConfiguration();

        configuration.setAllowedOrigins(
                List.of(
                        "http://localhost:5173",
                        frontendUrl
                )
        );

        configuration.setAllowedMethods(
                List.of(
                        "GET",
                        "POST",
                        "PUT",
                        "PATCH",
                        "DELETE",
                        "OPTIONS"
                )
        );

        configuration.setAllowedHeaders(List.of("*"));

        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/**", configuration);

        return source;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationFilter jwtAuthenticationFilter)
            throws Exception {

        http
                .cors(org.springframework.security.config.Customizer.withDefaults())

                .csrf(csrf -> csrf.disable())

                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                .authorizeHttpRequests(auth -> auth

                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()

                        .requestMatchers(
                                "/api/health",
                                "/api/auth/**",
                                "/ws",
                                "/ws/chat",
                                "/ws/commentary"
                        ).permitAll()

                        // Chat requires an authenticated FAN
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/matches/*/chat"
                        ).hasRole("FAN")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/matches/*/chat"
                        ).hasRole("FAN")

                        // Public match GET endpoints
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/matches",
                                "/api/matches/**"
                        ).permitAll()

                        // ADMIN: create matches and submit deliveries
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/matches/*/balls",
                                "/api/matches"
                        ).hasRole("ADMIN")

                        // ADMIN: automatic match simulation controls
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/matches/*/simulation/**"
                        ).hasRole("ADMIN")

                        // Existing simulation endpoint
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/matches/*/simulate"
                        ).hasRole("ADMIN")

                        // ADMIN: prediction scoring
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/matches/*/innings/*/overs/*/score"
                        ).hasRole("ADMIN")

                        .anyRequest().authenticated()
                )

                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }
}
