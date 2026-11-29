package com.wacoldo.usuarios.security;

import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import com.wacoldo.usuarios.model.Direccion;
import com.wacoldo.usuarios.repository.DireccionRepository;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

/**
 * Previene IDOR en `/api/v1/usuarios/direcciones/**`: un usuario solo puede operar sobre sus
 * propias direcciones (o cualquier dirección si es administrador). La identidad llega por las
 * cabeceras `X-User-Id` / `X-User-Roles` inyectadas por el API Gateway.
 */
@Component
@Profile("!test")
@RequiredArgsConstructor
public class DireccionOwnershipInterceptor implements HandlerInterceptor {

    private static final Pattern DIR_POR_USUARIO = Pattern.compile("^/api/v1/usuarios/direcciones/(\\d+)$");
    private static final Pattern DIR_PREDETERMINADA = Pattern.compile("^/api/v1/usuarios/direcciones/predeterminada/(\\d+)$");
    private static final Pattern DIR_POR_ID = Pattern.compile("^/api/v1/usuarios/direcciones/(?:id/)?(\\d+)$");

    private final DireccionRepository direccionRepository;

    @Value("${security.ownership.enabled:true}")
    private boolean enabled;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {

        if (!enabled) {
            return true;
        }
        String path = request.getRequestURI();
        if (!path.startsWith("/api/v1/usuarios/direcciones")) {
            return true;
        }

        String method = request.getMethod();
        String roles = request.getHeader("X-User-Roles");
        if (esAdmin(roles)) {
            return true;
        }

        Long callerId = parseLong(request.getHeader("X-User-Id"));
        if (callerId == null) {
            return denegar(response, "No se pudo determinar el usuario autenticado.");
        }

        // GET /direcciones/{usuarioId}  |  GET /predeterminada/{usuarioId}
        if ("GET".equals(method)) {
            Matcher porUsuario = DIR_POR_USUARIO.matcher(path);
            if (porUsuario.matches()) {
                return esPropietario(Long.valueOf(porUsuario.group(1)), callerId, response);
            }
            Matcher predeterminada = DIR_PREDETERMINADA.matcher(path);
            if (predeterminada.matches()) {
                return esPropietario(Long.valueOf(predeterminada.group(1)), callerId, response);
            }
            Matcher porId = DIR_POR_ID.matcher(path);
            if (porId.matches()) {
                return esPropietarioDeDireccion(Long.valueOf(porId.group(1)), callerId, response);
            }
        }

        // PUT / DELETE /direcciones/{id}
        if ("PUT".equals(method) || "DELETE".equals(method)) {
            Matcher porId = DIR_POR_ID.matcher(path);
            if (porId.matches()) {
                return esPropietarioDeDireccion(Long.valueOf(porId.group(1)), callerId, response);
            }
        }

        // POST /direcciones/{usuarioId} (alta a nombre de otro usuario): solo dueño o admin
        if ("POST".equals(method)) {
            Matcher porUsuario = DIR_POR_USUARIO.matcher(path);
            if (porUsuario.matches()) {
                return esPropietario(Long.valueOf(porUsuario.group(1)), callerId, response);
            }
        }
        return true;
    }

    private boolean esPropietarioDeDireccion(Long direccionId, Long callerId, HttpServletResponse response)
            throws IOException {
        Direccion direccion = direccionRepository.findById(direccionId).orElse(null);
        if (direccion == null) {
            return true; // se deja que el controlador responda 404
        }
        return esPropietario(direccion.getUsuarioId(), callerId, response);
    }

    private boolean esPropietario(Long propietarioId, Long callerId, HttpServletResponse response)
            throws IOException {
        if (propietarioId != null && propietarioId.equals(callerId)) {
            return true;
        }
        return denegar(response, "No tienes permiso para acceder a direcciones de otro usuario.");
    }

    private boolean esAdmin(String roles) {
        return roles != null && (roles.contains("ROLE_SUPER_ADMIN") || roles.contains("ROLE_ADMIN"));
    }

    private Long parseLong(String value) {
        try {
            return value == null || value.isBlank() ? null : Long.valueOf(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private boolean denegar(HttpServletResponse response, String mensaje) throws IOException {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType("application/json");
        response.getWriter().write("{\"error\":\"Forbidden\",\"message\":\"" + mensaje + "\"}");
        return false;
    }
}