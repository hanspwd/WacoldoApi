package com.wacoldo.gateway.security;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

/**
 * Valida localmente (stateless) el JWT HS256 emitido por iniciosesion-service.
 * No consulta a iniciosesion por request ni persiste el token.
 */
@Component
public class JwtService {

    private final SecretKey key;

    public JwtService(@Value("${security.jwt.secret}") String secret) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                    "security.jwt.secret debe tener al menos 32 bytes (256 bits) para HS256.");
        }
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    @SuppressWarnings("unchecked")
    public Optional<JwtPrincipal> validate(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            Long userId = toLong(claims.get("usuarioId"));
            List<String> roles = claims.get("roles", List.class);
            if (userId == null || roles == null) {
                return Optional.empty();
            }
            return Optional.of(new JwtPrincipal(userId, claims.getSubject(), roles, claims.getExpiration(), claims.getId()));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    private Long toLong(Object value) {
        return value instanceof Number number ? number.longValue() : null;
    }
}