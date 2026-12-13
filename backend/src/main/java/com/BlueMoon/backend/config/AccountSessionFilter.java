package com.BlueMoon.backend.config;

import com.BlueMoon.backend.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public class AccountSessionFilter extends OncePerRequestFilter {
    private final UserRepository users;
    private final LogoutHandler logout;

    public AccountSessionFilter(UserRepository users, LogoutHandler logout) {
        this.users = users;
        this.logout = logout;
    }

    // A password change invalidates sessions issued against the previous credential.
    public static String credentialFingerprint(String encodedPassword) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(encodedPassword.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException("SHA-256 is unavailable", error);
        }
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof UsernamePasswordAuthenticationToken && authentication.isAuthenticated()) {
            boolean current = users.findByUsername(authentication.getName())
                    .filter(user -> "ACTIVE".equals(user.getStatus()))
                    .map(user -> credentialFingerprint(user.getPassword()).equals(authentication.getDetails()))
                    .orElse(false);
            if (!current) logout.logout(request, response, authentication);
        }
        chain.doFilter(request, response);
    }
}
