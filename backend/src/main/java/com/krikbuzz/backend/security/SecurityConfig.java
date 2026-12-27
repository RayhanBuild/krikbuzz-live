
package com.krikbuzz.backend.security;

import com.krikbuzz.backend.repository.UserRepository;

import jakarta.servlet.DispatcherType;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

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

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationFilter jwtAuthenticationFilter)
            throws Exception {

        http
                .cors(Customizer.withDefaults())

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

                        // Existing public match GET endpoints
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
