package com.wegrow.hr_management.service;

import com.wegrow.hr_management.service.impl.JwtService;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String SECRET = "jwt-service-test-secret-key-at-least-32-characters";
    private static final String OTHER_SECRET = "another-jwt-secret-key-at-least-32-characters-long";
    private static final long EXPIRATION = 3600000L;

    private JwtService jwtService;
    private UserDetails userDetails;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secretKey", SECRET);
        ReflectionTestUtils.setField(jwtService, "jwtExpiration", EXPIRATION);

        userDetails = User.withUsername("test@wegrow.com")
                .password("encoded-password")
                .authorities("ROLE_EMPLOYE")
                .build();
    }

    @Test
    @DisplayName("generateToken - Génère un JWT contenant le sujet et le rôle")
    void generateToken_ContainsUsernameAndRole() {
        String token = jwtService.generateToken(userDetails, "EMPLOYE");

        assertNotNull(token);
        assertEquals(3, token.split("\\.").length);
        assertEquals("test@wegrow.com", jwtService.extractUsername(token));
        assertEquals("EMPLOYE", jwtService.extractClaim(token, claims -> claims.get("role", String.class)));
    }

    @Test
    @DisplayName("isTokenValid - Retourne true pour un token valide et non expiré")
    void isTokenValid_WithValidToken_ReturnsTrue() {
        String token = jwtService.generateToken(userDetails, "EMPLOYE");

        assertTrue(jwtService.isTokenValid(token, userDetails));
    }

    @Test
    @DisplayName("isTokenValid - Retourne false si le token appartient à un autre utilisateur")
    void isTokenValid_WithDifferentUsername_ReturnsFalse() {
        String token = jwtService.generateToken(userDetails, "EMPLOYE");
        UserDetails otherUser = User.withUsername("other@wegrow.com")
                .password("encoded-password")
                .authorities("ROLE_EMPLOYE")
                .build();

        assertFalse(jwtService.isTokenValid(token, otherUser));
    }

    @Test
    @DisplayName("isTokenValid - Rejette un token expiré (ExpiredJwtException)")
    void isTokenValid_WithExpiredToken_ThrowsExpiredJwtException() {
        SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        String expiredToken = Jwts.builder()
                .subject(userDetails.getUsername())
                .issuedAt(new Date(System.currentTimeMillis() - 7200000))
                .expiration(new Date(System.currentTimeMillis() - 3600000))
                .signWith(key)
                .compact();

        assertThrows(io.jsonwebtoken.ExpiredJwtException.class,
                () -> jwtService.isTokenValid(expiredToken, userDetails));
    }

    @Test
    @DisplayName("Validation de signature - Rejette un token signé avec une autre clé")
    void isTokenValid_WithTokenSignedByAnotherKey_ThrowsJwtException() {
        SecretKey otherKey = Keys.hmacShaKeyFor(OTHER_SECRET.getBytes(StandardCharsets.UTF_8));
        String forgedToken = Jwts.builder()
                .subject(userDetails.getUsername())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + EXPIRATION))
                .signWith(otherKey)
                .compact();

        assertThrows(JwtException.class, () -> jwtService.isTokenValid(forgedToken, userDetails));
    }

    @Test
    @DisplayName("Validation de signature - Rejette un token dont la signature est altérée")
    void isTokenValid_WithTamperedSignature_ThrowsJwtException() {
        String token = jwtService.generateToken(userDetails, "EMPLOYE");
        char lastChar = token.charAt(token.length() - 1);
        String tamperedToken = token.substring(0, token.length() - 1) + (lastChar == 'A' ? 'B' : 'A');

        assertThrows(JwtException.class, () -> jwtService.isTokenValid(tamperedToken, userDetails));
    }

    @Test
    @DisplayName("Validation de signature - Rejette un token malformé")
    void isTokenValid_WithMalformedToken_ThrowsJwtException() {
        assertThrows(JwtException.class, () -> jwtService.isTokenValid("not.a.valid.jwt", userDetails));
    }

    @Test
    @DisplayName("getExpirationTime - Retourne la durée d'expiration configurée")
    void getExpirationTime_ReturnsConfiguredValue() {
        assertEquals(EXPIRATION, jwtService.getExpirationTime());
    }
}
