package com.agrifresh.security;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class JwtTokenProviderTest {

    private JwtTokenProvider jwtTokenProvider;
    private JwtProperties jwtProperties;

    @BeforeEach
    void setUp() {
        jwtProperties = new JwtProperties();
        jwtProperties.setSecret("this-is-a-very-secure-jwt-secret-key-that-is-at-least-256-bits-long!");
        jwtProperties.setExpirationMinutes(60);
        jwtTokenProvider = new JwtTokenProvider(jwtProperties);
    }

    @Test
    void testJwtGenerationAndValidation() {
        UUID userId = UUID.randomUUID();
        String phone = "+919876543210";
        String fullName = "Farmer John";
        List<GrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("ROLE_FARMER"));

        String token = jwtTokenProvider.generateToken(userId, phone, fullName, authorities);

        assertThat(token).isNotBlank();
        assertThat(jwtTokenProvider.validateToken(token)).isTrue();
        assertThat(jwtTokenProvider.getUserIdFromToken(token)).isEqualTo(userId);

        Claims claims = jwtTokenProvider.getClaimsFromToken(token);
        assertThat(claims.getSubject()).isEqualTo(userId.toString());
        assertThat(claims.get("phoneNumber")).isEqualTo(phone);
        assertThat(claims.get("fullName")).isEqualTo(fullName);

        List<GrantedAuthority> tokenAuthorities = jwtTokenProvider.getAuthoritiesFromToken(token);
        assertThat(tokenAuthorities).extracting(GrantedAuthority::getAuthority).containsExactly("ROLE_FARMER");
    }

    @Test
    void testExpiredJwt() {
        jwtProperties.setExpirationMinutes(-5); // Expired 5 mins ago
        jwtTokenProvider = new JwtTokenProvider(jwtProperties);

        UUID userId = UUID.randomUUID();
        String token = jwtTokenProvider.generateToken(userId, "+919876543210", "Test User", List.of(new SimpleGrantedAuthority("ROLE_FARMER")));

        assertThat(jwtTokenProvider.validateToken(token)).isFalse();
    }

    @Test
    void testMalformedJwt() {
        String malformedToken = "invalid.jwt.token.string";
        assertThat(jwtTokenProvider.validateToken(malformedToken)).isFalse();
    }

    @Test
    void testInvalidJwtSignature() {
        UUID userId = UUID.randomUUID();
        String token = jwtTokenProvider.generateToken(userId, "+919876543210", "Test User", List.of(new SimpleGrantedAuthority("ROLE_FARMER")));

        // Token created with different secret
        JwtProperties otherProperties = new JwtProperties();
        otherProperties.setSecret("different-secret-key-that-is-also-very-long-and-at-least-256-bits!");
        JwtTokenProvider otherProvider = new JwtTokenProvider(otherProperties);

        assertThat(otherProvider.validateToken(token)).isFalse();
    }
}
