package com.wacoldo.gateway.security;

import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Firma HMAC-SHA256 de las peticiones internas que el gateway reenvía a los servicios.
 * Formato firmado: `ts|nonce|METODO|path|userId|roles`.
 */
@Component
public class InternalSigner {

    private final String secret;

    public InternalSigner(@Value("${security.internal.hmac.secret}") String secret) {
        this.secret = secret;
    }

    public String sign(String ts, String nonce, String method, String path, String userId, String roles) {
        try {
            String data = ts + "|" + nonce + "|" + method.toUpperCase() + "|" + path + "|" + userId + "|" + roles;
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo firmar la petición interna HMAC", e);
        }
    }
}