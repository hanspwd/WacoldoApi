package com.wacoldo.productos.security;

import java.nio.charset.StandardCharsets;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Fail-fast de secretos (estándar de industria). Ver {@code iniciosesion-service} para el detalle.
 */
@Component
public class SecretsGuard implements InitializingBean {

    private static final String HMAC_DEV_DEFAULT =
            "wacoldo-internal-hmac-shared-secret-please-change-32b";

    @Value("${security.internal.hmac.secret:}")
    private String hmacSecret;

    @Value("${app.security.strict-secrets:false}")
    private boolean strict;

    @Override
    public void afterPropertiesSet() {
        validar("security.internal.hmac.secret", hmacSecret, HMAC_DEV_DEFAULT);
    }

    private void validar(String nombre, String valor, String devDefault) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalStateException(
                    "Secreto obligatorio ausente: '" + nombre + "'. Defínelo por variable de entorno o secret manager.");
        }
        if (valor.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("El secreto '" + nombre + "' debe tener al menos 32 bytes (256 bits).");
        }
        if (strict && valor.equals(devDefault)) {
            throw new IllegalStateException(
                    "El secreto '" + nombre + "' usa el valor de ejemplo; cámbialo (app.security.strict-secrets=true).");
        }
    }
}
