package com.wacoldo.gateway.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class InternalSignerTest {

    private final InternalSigner signer = new InternalSigner("test-internal-hmac-secret-key-at-least-32bytes!!");

    @Test
    @DisplayName("la firma es determinista para los mismos datos")
    void firmaDeterminista() {
        String a = signer.sign("1000", "nonce", "POST", "/api/v1/auth/login", "", "");
        String b = signer.sign("1000", "nonce", "POST", "/api/v1/auth/login", "", "");
        assertThat(a).isEqualTo(b);
    }

    @Test
    @DisplayName("la firma cambia si cambia la ruta o la identidad")
    void firmaSensibleAlContexto() {
        String base = signer.sign("1000", "nonce", "GET", "/api/v1/pedidos/1", "7", "ROLE_CLIENTE");
        String otraRuta = signer.sign("1000", "nonce", "GET", "/api/v1/pedidos/2", "7", "ROLE_CLIENTE");
        String otroUser = signer.sign("1000", "nonce", "GET", "/api/v1/pedidos/1", "8", "ROLE_CLIENTE");

        assertThat(base).isNotEqualTo(otraRuta);
        assertThat(base).isNotEqualTo(otroUser);
    }

    @Test
    @DisplayName("produce un hex de 64 caracteres (SHA-256)")
    void longitudHex() {
        String firma = signer.sign("1000", "nonce", "POST", "/x", "", "");
        assertThat(firma).hasSize(64);
    }
}