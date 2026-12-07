package com.wacoldo.auth.controller;

import com.wacoldo.auth.dto.*;
import com.wacoldo.auth.service.LoginCuentaService;
import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Autenticación", description = "Login, sesión y credenciales de Wacoldo")
public class LoginCuentaController {

    private final LoginCuentaService loginCuentaService;

    // ── POST /api/v1/auth/credencial  (crear credencial al registrar usuario) ──

    @Hidden
    @PostMapping("/credencial")
    public ResponseEntity<MensajeResponse> crearCredencial(
            @Valid @RequestBody CrearCredencialRequest request) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(loginCuentaService.crearCredencial(request));
    }

    // ── POST /api/v1/auth/login ─────────────────────────────────────────────────

    @Operation(summary = "Iniciar sesión (PÚBLICO) — devuelve el JWT")
    @PostMapping("/login")
    public ResponseEntity<IniciarSesionResponse> iniciarSesion(
            @Valid @RequestBody IniciarSesionRequest request) {
        return ResponseEntity.ok(loginCuentaService.iniciarSesion(request));
    }

    // ── POST /api/v1/auth/logout ────────────────────────────────────────────────

    @Operation(summary = "Cerrar sesión (revoca el token)")
    @PostMapping("/logout")
    public ResponseEntity<MensajeResponse> cerrarSesion(
            @Valid @RequestBody CerrarSesionRequest request) {
        return ResponseEntity.ok(loginCuentaService.cerrarSesion(request));
    }

    // ── POST /api/v1/auth/validar ───────────────────────────────────────────────

    @Operation(summary = "Validar un token JWT (requiere sesión)")
    @PostMapping("/validar")
    public ResponseEntity<AutenticarJWTResponse> autenticarJWT(
            @Valid @RequestBody AutenticarJWTRequest request) {
        return ResponseEntity.ok(loginCuentaService.autenticarJWT(request));
    }

    // ── GET /api/v1/auth/revocado/{jti}  (uso interno del gateway) ──────────────

    @Hidden
    @GetMapping("/revocado/{jti}")
    public ResponseEntity<Map<String, Boolean>> estaRevocado(@PathVariable String jti) {
        return ResponseEntity.ok(Map.of("revocado", loginCuentaService.estaRevocado(jti)));
    }

    // ── PUT /api/v1/auth/correo ─────────────────────────────────────────────────

    @Operation(summary = "Cambiar mi correo (solo el dueño o un admin)")
    @PutMapping("/correo")
    public ResponseEntity<MensajeResponse> cambiarCorreo(
            @Valid @RequestBody CambiarCorreoRequest request,
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader,
            @RequestHeader(value = "X-User-Roles", required = false) String rolesHeader) {
        assertPuedeModificar(request.getUsuarioId(), userIdHeader, rolesHeader);
        return ResponseEntity.ok(loginCuentaService.cambiarCorreo(request));
    }

    // ── PUT /api/v1/auth/contrasena ─────────────────────────────────────────────

    @Operation(summary = "Cambiar mi contraseña (solo el dueño o un admin)")
    @PutMapping("/contrasena")
    public ResponseEntity<MensajeResponse> cambiarContrasena(
            @Valid @RequestBody CambiarContrasenaRequest request,
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader,
            @RequestHeader(value = "X-User-Roles", required = false) String rolesHeader) {
        assertPuedeModificar(request.getUsuarioId(), userIdHeader, rolesHeader);
        return ResponseEntity.ok(loginCuentaService.cambiarContrasena(request));
    }

    // ── POST /api/v1/auth/recuperar ─────────────────────────────────────────────

    @Operation(summary = "Recuperar contraseña (PÚBLICO)")
    @PostMapping("/recuperar")
    public ResponseEntity<MensajeResponse> recuperarCredenciales(
            @Valid @RequestBody RecuperarCredencialesRequest request) {
        return ResponseEntity.ok(loginCuentaService.recuperarCredenciales(request));
    }

    // ── POST /api/v1/auth/restablecer ───────────────────────────────────────────

    @Operation(summary = "Restablecer contraseña con token (PÚBLICO)")
    @PostMapping("/restablecer")
    public ResponseEntity<MensajeResponse> restablecerConToken(
            @Valid @RequestBody RestablecerConTokenRequest request) {
        return ResponseEntity.ok(loginCuentaService.restablecerConToken(request));
    }

    // ── DELETE /api/v1/auth/inhabilitar ─────────────────────────────────────────

    @Operation(summary = "Inhabilitar credenciales de un usuario (solo admin)")
    @DeleteMapping("/inhabilitar")
    public ResponseEntity<MensajeResponse> inhabilitarCredenciales(
            @Valid @RequestBody InhabilitarCredencialesRequest request) {
        return ResponseEntity.ok(loginCuentaService.inhabilitarCredenciales(request));
    }

    /**
     * Control anti-escalada: solo el dueño (X-User-Id == usuarioId) o un admin puede
     * cambiar el correo/contraseña. El gateway inyecta X-User-Id y X-User-Roles.
     */
    private static void assertPuedeModificar(Long usuarioId, String userIdHeader, String rolesHeader) {
        String roles = rolesHeader == null ? "" : rolesHeader.toUpperCase();
        boolean admin = roles.contains("ROLE_ADMIN") || roles.contains("ROLE_SUPER_ADMIN");
        if (admin) {
            return;
        }
        boolean esPropio = userIdHeader != null && userIdHeader.trim().equals(String.valueOf(usuarioId));
        if (!esPropio) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Solo puedes modificar tus propias credenciales.");
        }
    }
}
