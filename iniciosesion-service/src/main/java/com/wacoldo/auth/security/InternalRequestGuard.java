package com.wacoldo.auth.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Verifica la firma HMAC-SHA256 que el API Gateway agrega a cada petición interna.
 *
 * Formato firmado: `ts|nonce|METODO|path|userId|roles`
 * Cabeceras: `X-Internal-Timestamp`, `X-Internal-Nonce`, `X-Internal-Signature`,
 * `X-User-Id`, `X-User-Roles`.
 *
 * Rechaza peticiones que no vengan del gateway (defensa en profundidad: evita bypass).
 * En el perfil `test` está deshabilitado para no romper las pruebas.
 */
@Component
public class InternalRequestGuard extends OncePerRequestFilter {

    @Value("${security.internal.hmac.enabled:true}")
    private boolean enabled;

    @Value("${security.internal.hmac.secret}")
    private String secret;

    @Value("${security.internal.hmac.max-skew-ms:120000}")
    private long maxSkewMs;

    /**
     * Rutas que no requieren firma interna: salud y documentación OpenAPI.
     * La documentación no expone datos de negocio y debe poder consultarse
     * desde el navegador (Swagger UI) sin la firma del gateway.
     */
    private static final String[] RUTAS_SIN_FIRMA = {
            "/actuator", "/doc", "/swagger-ui", "/v3/api-docs", "/webjars"
    };

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        if (!enabled || "OPTIONS".equalsIgnoreCase(request.getMethod())
                || sinFirma(request.getRequestURI())) {
            chain.doFilter(request, response);
            return;
        }

        String ts = request.getHeader("X-Internal-Timestamp");
        String nonce = request.getHeader("X-Internal-Nonce");
        String signature = request.getHeader("X-Internal-Signature");
        String userId = headerOrEmpty(request, "X-User-Id");
        String roles = headerOrEmpty(request, "X-User-Roles");

        if (!isValid(ts, nonce, signature, request.getMethod(), request.getRequestURI(), userId, roles)) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.getWriter().write(
                    "{\"error\":\"Unauthorized\",\"message\":\"Firma interna HMAC inválida o ausente.\"}");
            return;
        }

        chain.doFilter(request, response);
    }

    private boolean sinFirma(String uri) {
        for (String prefijo : RUTAS_SIN_FIRMA) {
            if (uri.startsWith(prefijo)) {
                return true;
            }
        }
        return false;
    }

    private String headerOrEmpty(HttpServletRequest request, String name) {
        String value = request.getHeader(name);
        return value == null ? "" : value;
    }

    private boolean isValid(String ts, String nonce, String signature,
                            String method, String path, String userId, String roles) {
        if (ts == null || nonce == null || signature == null) {
            return false;
        }
        try {
            long timestamp = Long.parseLong(ts);
            if (Math.abs(System.currentTimeMillis() - timestamp) > maxSkewMs) {
                return false;
            }
            byte[] expected = hmac(ts, nonce, method, path, userId, roles)
                    .getBytes(StandardCharsets.UTF_8);
            return MessageDigest.isEqual(expected, signature.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            return false;
        }
    }

    private String hmac(String ts, String nonce, String method, String path,
                        String userId, String roles) throws Exception {
        String data = ts + "|" + nonce + "|" + method.toUpperCase() + "|" + path + "|" + userId + "|" + roles;
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
    }
}