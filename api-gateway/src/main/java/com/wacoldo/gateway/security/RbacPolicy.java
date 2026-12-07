package com.wacoldo.gateway.security;

import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;

/**
 * Política RBAC del gateway: decide, por método HTTP + ruta, si el recurso es
 * público, requiere autenticación o exige roles concretos.
 *
 * Roles canónicos: ROLE_SUPER_ADMIN, ROLE_ADMIN, ROLE_VENDEDOR, ROLE_CLIENTE.
 */
@Component
public class RbacPolicy {

    public enum Type { PUBLIC, AUTHENTICATED, ROLES }

    public record Decision(Type type, Set<String> roles) {
        public static final Decision PUBLIC = new Decision(Type.PUBLIC, Set.of());
        public static final Decision AUTHENTICATED = new Decision(Type.AUTHENTICATED, Set.of());
        public static Decision roles(Set<String> roles) { return new Decision(Type.ROLES, roles); }
    }

    private record Rule(String method, List<String> patterns, Decision decision) {
    }

    private static final Set<String> SUPER = Set.of("ROLE_SUPER_ADMIN");
    private static final Set<String> ADMIN = Set.of("ROLE_SUPER_ADMIN", "ROLE_ADMIN");
    private static final Set<String> STAFF = Set.of("ROLE_SUPER_ADMIN", "ROLE_ADMIN", "ROLE_VENDEDOR");

    private final AntPathMatcher matcher = new AntPathMatcher();

    private final List<Rule> rules = List.of(
            // Fallback del Circuit Breaker (interno del gateway)
            new Rule("*", List.of("/fallback"), Decision.PUBLIC),
            // Autenticación pública (login, logout, recuperación, restablecimiento)
            new Rule("POST", List.of("/api/v1/auth/login", "/api/v1/auth/logout",
                    "/api/v1/auth/recuperar", "/api/v1/auth/restablecer"), Decision.PUBLIC),
            // Registro público de clientes
            new Rule("POST", List.of("/api/v1/usuarios/registro"), Decision.PUBLIC),
            // Catálogo admin/inventario ANTES del GET público
            new Rule("*", List.of("/api/v1/productos/admin/**"), Decision.roles(ADMIN)),
            new Rule("*", List.of("/api/v1/productos/inventario/**"), Decision.roles(STAFF)),
            // Catálogo de lectura pública
            new Rule("GET", List.of("/api/v1/productos/**"), Decision.PUBLIC),
            // Escrituras de catálogo (staff)
            new Rule("POST", List.of("/api/v1/productos/**"), Decision.roles(STAFF)),
            new Rule("PUT", List.of("/api/v1/productos/**"), Decision.roles(STAFF)),
            new Rule("PATCH", List.of("/api/v1/productos/**"), Decision.roles(STAFF)),
            new Rule("DELETE", List.of("/api/v1/productos/**"), Decision.roles(STAFF)),
            // Formulario público de contacto (enviar)
            new Rule("POST", List.of("/api/v1/contacto/mensajes"), Decision.PUBLIC),
            // Bandeja de contacto (LEER mensajes): solo staff
            new Rule("GET", List.of("/api/v1/contacto/mensajes/**"), Decision.roles(STAFF)),
            // Direcciones del propio usuario (cualquier autenticado)
            new Rule("*", List.of("/api/v1/usuarios/direcciones/**"), Decision.AUTHENTICATED),
            // Gestión de usuarios/roles: solo super-admin
            new Rule("*", List.of("/api/v1/usuarios/**"), Decision.roles(SUPER)),
            // Dominios que solo requieren autenticación
            new Rule("*", List.of("/api/v1/carrito/**"), Decision.AUTHENTICATED),
            // Pedidos: LISTAR TODOS solo staff; el cliente ve los suyos vía /pedidos/cliente
            new Rule("GET", List.of("/api/v1/pedidos"), Decision.roles(STAFF)),
            new Rule("*", List.of("/api/v1/pedidos/**"), Decision.AUTHENTICATED),
            // Pagos: LISTAR TODOS solo staff
            new Rule("GET", List.of("/api/v1/pagos"), Decision.roles(STAFF)),
            new Rule("*", List.of("/api/v1/pagos/**"), Decision.AUTHENTICATED),
            new Rule("*", List.of("/api/v1/soporte/**", "/api/v1/contacto/**", "/api/v1/resenas/**",
                    "/api/v1/notificaciones/**", "/api/v1/mensajes-chat/**", "/api/v1/categoria-ticket/**",
                    "/api/v1/estado-ticket/**", "/api/v1/canal-notificacion/**"), Decision.AUTHENTICATED),
            // Operaciones SENSIBLES del dominio auth: solo SUPER_ADMIN. Bloquear credenciales,
            // crear credenciales y consultar revocación son acciones admin/internas (no para clientes).
            new Rule("*", List.of("/api/v1/auth/inhabilitar"), Decision.roles(SUPER)),
            new Rule("*", List.of("/api/v1/auth/credencial"), Decision.roles(SUPER)),
            new Rule("*", List.of("/api/v1/auth/revocado/**"), Decision.roles(SUPER)),
            // Resto de auth (cambio de correo/contraseña propios) autenticado
            new Rule("*", List.of("/api/v1/auth/**"), Decision.AUTHENTICATED),
            // Documentación y health
            new Rule("GET", List.of("/actuator/health", "/v3/api-docs/**", "/doc/**", "/webjars/**"),
                    Decision.PUBLIC)
    );

    public Decision authorize(String method, String path) {
        String normalizedMethod = method == null ? "" : method.toUpperCase();
        for (Rule rule : rules) {
            if (!"*".equals(rule.method()) && !rule.method().equals(normalizedMethod)) {
                continue;
            }
            for (String pattern : rule.patterns()) {
                if (matcher.match(pattern, path)) {
                    return rule.decision();
                }
            }
        }
        // Por defecto cualquier ruta /api/** requiere autenticación
        return Decision.AUTHENTICATED;
    }
}