package com.wacoldo.pedidos.config;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HexFormat;
import java.util.UUID;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.web.client.RestTemplate;

/**
 * RestTemplate con firma HMAC-SHA256 saliente para las llamadas internas
 * (pedidos -> catalogo-inventario). Garantiza que el servicio destino
 * acepte la petición solo si proviene de un componente interno confiable.
 */
@Configuration
public class RestTemplateConfig {

    @Value("${security.internal.hmac.enabled:true}")
    private boolean hmacEnabled;

    @Value("${security.internal.hmac.secret:}")
    private String hmacSecret;

    @Bean
    public RestTemplate restTemplate() {
        var httpClient = java.net.http.HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        var requestFactory = new org.springframework.http.client.JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(10));
        RestTemplate rest = new RestTemplate(requestFactory);
        if (hmacEnabled && hmacSecret != null && !hmacSecret.isBlank()) {
            rest.getInterceptors().add(internalHmacInterceptor());
        }
        return rest;
    }

    private ClientHttpRequestInterceptor internalHmacInterceptor() {
        return (request, body, execution) -> {
            String ts = String.valueOf(System.currentTimeMillis());
            String nonce = UUID.randomUUID().toString();
            String method = request.getMethod().name();
            String path = request.getURI().getPath();
            String userId = firstHeader(request, "X-User-Id");
            String roles = firstHeader(request, "X-User-Roles");
            String signature = hmac(ts, nonce, method, path, userId, roles);

            request.getHeaders().set("X-Internal-Timestamp", ts);
            request.getHeaders().set("X-Internal-Nonce", nonce);
            request.getHeaders().set("X-Internal-Signature", signature);
            request.getHeaders().set("X-Internal-Only", "true");
            return execution.execute(request, body);
        };
    }

    private String firstHeader(HttpRequest request, String name) {
        String value = request.getHeaders().getFirst(name);
        return value == null ? "" : value;
    }

    private String hmac(String ts, String nonce, String method, String path, String userId, String roles) {
        try {
            String data = ts + "|" + nonce + "|" + method.toUpperCase() + "|" + path + "|" + userId + "|" + roles;
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(hmacSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo firmar la petición interna HMAC", e);
        }
    }
}
