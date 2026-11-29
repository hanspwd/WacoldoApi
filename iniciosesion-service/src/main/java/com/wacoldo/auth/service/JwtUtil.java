package com.wacoldo.auth.service;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@Component
public class JwtUtil {

    private final SecretKey secretKey;
    private final long expirationMs;

    @Value("${jwt.issuer:wacoldo-auth}")
    private String issuer = "wacoldo-auth";

    public JwtUtil(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.expiration}") long expirationMs) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                    "jwt.secret debe tener al menos 32 bytes (256 bits) para firmar con HS256.");
        }
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMs = expirationMs;
    }

    // ── Generar token ─────────────────────────────────────────────────────────

    public String generarToken(Long usuarioId, String correo, List<String> roles) {
        Date ahora = new Date();
        Date expiracion = new Date(ahora.getTime() + expirationMs);

        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .issuer(issuer)
                .subject(correo)
                .claim("usuarioId", usuarioId)
                .claim("roles", roles)
                .issuedAt(ahora)
                .expiration(expiracion)
                .signWith(secretKey)
                .compact();
    }

    // ── Validar y extraer claims ──────────────────────────────────────────────

    public Claims validarYObtenerClaims(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean esTokenValido(String token) {
        try {
            validarYObtenerClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    public String obtenerCorreo(String token) {
        return validarYObtenerClaims(token).getSubject();
    }

    /** Identificador único del token (jti) — usado para la lista de revocación. */
    public String obtenerJti(String token) {
        return validarYObtenerClaims(token).getId();
    }

    public Long obtenerUsuarioId(String token) {
        Claims claims = validarYObtenerClaims(token);
        return claims.get("usuarioId", Long.class);
    }

    @SuppressWarnings("unchecked")
    public List<String> obtenerRoles(String token) {
        Claims claims = validarYObtenerClaims(token);
        return (List<String>) claims.get("roles");
    }

    public Date obtenerExpiracion(String token) {
        return validarYObtenerClaims(token).getExpiration();
    }

    public long getExpirationMs() {
        return expirationMs;
    }
}
