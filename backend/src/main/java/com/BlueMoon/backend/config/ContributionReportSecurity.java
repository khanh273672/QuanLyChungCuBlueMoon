package com.BlueMoon.backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class ContributionReportSecurity {
    @Bean
    @Order(1)
    SecurityFilterChain reportAccess(HttpSecurity http, JdbcTemplate jdbc) throws Exception {
        // Registration retains its existing public endpoint. This chain protects report reads.
        var provider = new DaoAuthenticationProvider(username -> jdbc.query("""
                SELECT username, password
                FROM users
                WHERE username = ? AND role = 'ADMIN' AND status = 'ACTIVE'
                """, (rs, row) -> User.withUsername(rs.getString("username"))
                .password(rs.getString("password")).roles("ADMIN").build(), username)
                .stream().findFirst().orElseThrow(() -> new UsernameNotFoundException("Administrator not found")));
        provider.setPasswordEncoder(new BCryptPasswordEncoder());

        return http.securityMatcher("/api/admin/contribution-reports/**")
                .authenticationProvider(provider)
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/api/admin/contribution-reports/**").hasRole("ADMIN")
                        .anyRequest().denyAll())
                .httpBasic(Customizer.withDefaults())
                .build();
    }
}
