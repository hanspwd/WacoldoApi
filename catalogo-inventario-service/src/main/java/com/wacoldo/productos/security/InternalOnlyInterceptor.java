package com.wacoldo.productos.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Protege endpoints internos de inventario (descontar/reponer stock) que solo deben
 * invocarse entre microservicios (desde pedidos-service). El API Gateway elimina la
 * cabecera {@code X-Internal-Only} de las peticiones de clientes.
 */
@Component
public class InternalOnlyInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        if (!"true".equalsIgnoreCase(request.getHeader("X-Internal-Only"))) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json");
            response.getWriter().write(
                    "{\"error\":\"Forbidden\",\"message\":\"Endpoint interno: solo invocable por otros microservicios.\"}");
            return false;
        }
        return true;
    }
}