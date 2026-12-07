package com.wacoldo.gateway.filter;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import com.wacoldo.gateway.security.InternalSigner;
import com.wacoldo.gateway.security.JwtPrincipal;
import com.wacoldo.gateway.security.JwtService;
import com.wacoldo.gateway.security.RbacPolicy;
import com.wacoldo.gateway.security.RevocationClient;

import reactor.core.publisher.Mono;

/**
 * Filtro global de autenticación + autorización (RBAC) del API Gateway.
 *
 * - Valida el JWT HS256 localmente (stateless, no llama a iniciosesion).
 * - Aplica RBAC por método + ruta (público / autenticado / roles).
 * - Elimina cabeceras falsificadas por el cliente (X-User-*, X-Internal-*).
 * - Reinyecta identidad confiable + firma HMAC interna para los servicios.
 */
@Component
public class AuthRbacGlobalFilter implements GlobalFilter, Ordered {

    private final JwtService jwtService;
    private final RbacPolicy rbacPolicy;
    private final InternalSigner internalSigner;
    private final RevocationClient revocationClient;

    public AuthRbacGlobalFilter(JwtService jwtService, RbacPolicy rbacPolicy,
                                InternalSigner internalSigner, RevocationClient revocationClient) {
        this.jwtService = jwtService;
        this.rbacPolicy = rbacPolicy;
        this.internalSigner = internalSigner;
        this.revocationClient = revocationClient;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String method = request.getMethod().name();
        String path = request.getURI().getPath();

        if ("OPTIONS".equalsIgnoreCase(method)) {
            return chain.filter(exchange);
        }

        RbacPolicy.Decision decision = rbacPolicy.authorize(method, path);

        if (decision.type() == RbacPolicy.Type.PUBLIC) {
            return chain.filter(withInternalContext(exchange, "", ""));
        }

        String authHeader = request.getHeaders().getFirst("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return unauthorized(exchange, "Token de acceso ausente.");
        }

        Optional<JwtPrincipal> principalOpt = jwtService.validate(authHeader.substring(7));
        if (principalOpt.isEmpty()) {
            return unauthorized(exchange, "Token de acceso inválido o expirado.");
        }

        JwtPrincipal principal = principalOpt.get();
        List<String> roles = principal.roles() == null ? List.of() : principal.roles();

        if (decision.type() == RbacPolicy.Type.ROLES) {
            boolean allowed = roles.stream().anyMatch(decision.roles()::contains);
            if (!allowed) {
                return forbidden(exchange, "No tienes permisos para acceder a este recurso.");
            }
        }

        String userId = String.valueOf(principal.userId());
        String rolesValue = String.join(",", roles);

        return revocationClient.estaRevocado(principal.jti()).flatMap(revoked ->
                revoked
                        ? unauthorized(exchange, "La sesión fue revocada (logout).")
                        : chain.filter(withInternalContext(exchange, userId, rolesValue)));
    }

    private ServerWebExchange withInternalContext(ServerWebExchange exchange, String userId, String roles) {
        ServerHttpRequest request = exchange.getRequest();
        String method = request.getMethod().name();
        String path = request.getURI().getPath();

        String timestamp = String.valueOf(System.currentTimeMillis());
        String nonce = UUID.randomUUID().toString();
        String signature = internalSigner.sign(timestamp, nonce, method, path, userId, roles);

        ServerHttpRequest mutated = request.mutate()
                .headers(headers -> {
                    // Nunca confiar en cabeceras de identidad enviadas por el cliente
                    headers.remove("X-User-Id");
                    headers.remove("X-User-Roles");
                    headers.remove("X-Internal-Timestamp");
                    headers.remove("X-Internal-Nonce");
                    headers.remove("X-Internal-Signature");
                    headers.remove("X-Internal-Only");

                    if (!userId.isEmpty()) {
                        headers.set("X-User-Id", userId);
                    }
                    if (!roles.isEmpty()) {
                        headers.set("X-User-Roles", roles);
                    }
                    headers.set("X-Internal-Timestamp", timestamp);
                    headers.set("X-Internal-Nonce", nonce);
                    headers.set("X-Internal-Signature", signature);
                })
                .build();

        return exchange.mutate().request(mutated).build();
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange, String message) {
        return writeError(exchange, HttpStatus.UNAUTHORIZED, message);
    }

    private Mono<Void> forbidden(ServerWebExchange exchange, String message) {
        return writeError(exchange, HttpStatus.FORBIDDEN, message);
    }

    private Mono<Void> writeError(ServerWebExchange exchange, HttpStatus status, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"error\":\"" + status.getReasonPhrase() + "\",\"message\":\"" + message + "\"}";
        DataBuffer buffer = response.bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 100;
    }
}