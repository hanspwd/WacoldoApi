package com.wacoldo.gateway.security;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import reactor.core.publisher.Mono;

/**
 * Verifica la revocación del JWT consultando a iniciosesion-service si el {@code jti} está en la
 * lista de revocación (logout). Los resultados se cachean para no golpear el servicio por request.
 *
 * Con {@code security.revocation.fail-open=true} (default), si iniciosesion no responde se permite
 * la petición (la firma y expiración ya fueron validadas). Con {@code false}, se rechaza.
 */
@Component
public class RevocationClient {

    private static final Logger log = LoggerFactory.getLogger(RevocationClient.class);

    private record Cached(boolean revoked, long expiresAt) {
    }

    private final WebClient webClient;
    private final InternalSigner signer;
    private final String authBaseUrl;
    private final boolean enabled;
    private final boolean failOpen;
    private final long cacheTtlMs;
    private final long revokedCacheTtlMs;
    private final Map<String, Cached> cache = new ConcurrentHashMap<>();

    public RevocationClient(InternalSigner signer,
                            @Value("${AUTH_SERVICE_URI:http://localhost:8086}") String authBaseUrl,
                            @Value("${security.revocation.enabled:true}") boolean enabled,
                            @Value("${security.revocation.fail-open:true}") boolean failOpen,
                            @Value("${security.revocation.cache-ttl-ms:30000}") long cacheTtlMs,
                            @Value("${security.revocation.revoked-cache-ttl-ms:300000}") long revokedCacheTtlMs) {
        this.webClient = WebClient.builder().build();
        this.signer = signer;
        this.authBaseUrl = authBaseUrl;
        this.enabled = enabled;
        this.failOpen = failOpen;
        this.cacheTtlMs = cacheTtlMs;
        this.revokedCacheTtlMs = revokedCacheTtlMs;
    }

    public Mono<Boolean> estaRevocado(String jti) {
        if (!enabled || jti == null || jti.isBlank()) {
            return Mono.just(false);
        }

        long now = System.currentTimeMillis();
        Cached cached = cache.get(jti);
        if (cached != null && cached.expiresAt() > now) {
            return Mono.just(cached.revoked());
        }

        String ts = String.valueOf(now);
        String nonce = UUID.randomUUID().toString();
        String path = "/api/v1/auth/revocado/" + jti;
        String signature = signer.sign(ts, nonce, "GET", path, "", "");

        return webClient.get()
                .uri(authBaseUrl + path)
                .header("X-Internal-Timestamp", ts)
                .header("X-Internal-Nonce", nonce)
                .header("X-Internal-Signature", signature)
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofSeconds(3))
                .map(body -> body != null && body.contains("true"))
                .doOnNext(revoked -> cache.put(jti, new Cached(revoked,
                        System.currentTimeMillis() + (revoked ? revokedCacheTtlMs : cacheTtlMs))))
                .onErrorResume(e -> {
                    log.warn("No se pudo verificar la revocación del token (jti={}): {}", jti, e.getMessage());
                    return Mono.just(!failOpen);
                });
    }
}