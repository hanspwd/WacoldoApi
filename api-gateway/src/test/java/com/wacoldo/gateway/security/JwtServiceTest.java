package com.wacoldo.gateway.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

class JwtServiceTest {

    private static final String SECRET = "7b9b1d2e4f6a8c0e2d4f6a8b0c2e4f6a8b0c2e4f6a8b0c2e4f6a8b0c2e4f6a8b";
    private static final String OTHER_SECRET = "1111111111111111111111111111111111111111111111111111111111111111";

    private final JwtService jwtService = new JwtService(SECRET);

    private SecretKey keyOf(String secret) {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    private String token(String secret, Long userId, List<String> roles, long expiresInMs) {
        Date now = new Date();
        return Jwts.builder()
                .issuer("wacoldo-auth")
                .subject("user@duoc.cl")
                .claim("usuarioId", userId)
                .claim("roles", roles)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expiresInMs))
                .signWith(keyOf(secret), Jwts.SIG.HS256)
                .compact();
    }

    @Test
    @DisplayName("valida un token correctamente firmado y extrae los claims")
    void validaTokenCorrecto() {
        String token = token(SECRET, 7L, List.of("ROLE_ADMIN"), 60_000);

        var principal = jwtService.validate(token);

        assertThat(principal).isPresent();
        assertThat(principal.get().userId()).isEqualTo(7L);
        assertThat(principal.get().correo()).isEqualTo("user@duoc.cl");
        assertThat(principal.get().roles()).containsExactly("ROLE_ADMIN");
    }

    @Test
    @DisplayName("rechaza un token firmado con otro secreto")
    void rechazaFirmaInvalida() {
        String token = token(OTHER_SECRET, 7L, List.of("ROLE_ADMIN"), 60_000);

        assertThat(jwtService.validate(token)).isEmpty();
    }

    @Test
    @DisplayName("rechaza un token expirado")
    void rechazaTokenExpirado() {
        String token = token(SECRET, 7L, List.of("ROLE_ADMIN"), -60_000);

        assertThat(jwtService.validate(token)).isEmpty();
    }

    @Test
    @DisplayName("rechaza un token malformado o vacío")
    void rechazaTokenMalformado() {
        assertThat(jwtService.validate("no-es-un-jwt")).isEmpty();
        assertThat(jwtService.validate("")).isEmpty();
    }

    @Test
    @DisplayName("rechaza un token sin claim usuarioId")
    void rechazaSinUsuarioId() {
        Date now = new Date();
        String token = Jwts.builder()
                .subject("user@duoc.cl")
                .claim("roles", List.of("ROLE_ADMIN"))
                .issuedAt(now)
                .expiration(new Date(now.getTime() + 60_000))
                .signWith(keyOf(SECRET), Jwts.SIG.HS256)
                .compact();

        assertThat(jwtService.validate(token)).isEmpty();
    }
}