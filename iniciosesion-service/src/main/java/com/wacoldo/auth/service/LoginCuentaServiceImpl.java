package com.wacoldo.auth.service;

import com.wacoldo.auth.dto.*;
import com.wacoldo.auth.exception.*;
import com.wacoldo.auth.model.Credencial;
import com.wacoldo.auth.model.TokenRecuperacion;
import com.wacoldo.auth.model.TokenRevocado;
import com.wacoldo.auth.repository.CredencialRepository;
import com.wacoldo.auth.repository.TokenRecuperacionRepository;
import com.wacoldo.auth.repository.TokenRevocadoRepository;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Base64;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LoginCuentaServiceImpl implements LoginCuentaService {

    private final CredencialRepository credencialRepository;
    private final TokenRecuperacionRepository tokenRecuperacionRepository;
    private final TokenRevocadoRepository tokenRevocadoRepository;
    private final JwtUtil jwtUtil;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    // ── Crear credencial ──────────────────────────────────────────────────────

    @Override
    @Transactional
    public MensajeResponse crearCredencial(CrearCredencialRequest request) {
        if (credencialRepository.existsByCorreoAcceso(request.getCorreo())) {
            throw new CorreoDuplicadoException(
                    "El correo '" + request.getCorreo() + "' ya está registrado.");
        }

        String rol = request.getRol() != null ? request.getRol() : "ROLE_USER";

        Credencial credencial = Credencial.builder()
                .usuarioId(request.getUsuarioId())
                .correoAcceso(request.getCorreo())
                .contrasenaHash(passwordEncoder.encode(request.getContrasena()))
                .cuentaBloqueada(false)
                .rolAcceso(rol)
                .build();

        credencialRepository.save(credencial);
        return MensajeResponse.de("Credencial creada exitosamente.");
    }

    // ── Iniciar sesión ────────────────────────────────────────────────────────

    @Override
    @Transactional
    public IniciarSesionResponse iniciarSesion(IniciarSesionRequest request) {
        Credencial credencial = credencialRepository
                .findByCorreoAcceso(request.getCorreo())
                .orElseThrow(() -> new AutenticacionException("Correo o contraseña incorrectos."));

        if (Boolean.TRUE.equals(credencial.getCuentaBloqueada())) {
            throw new CuentaBloqueadaException("La cuenta está bloqueada. Contacte al administrador.");
        }

        if (!passwordEncoder.matches(request.getContrasena(), credencial.getContrasenaHash())) {
            throw new AutenticacionException("Correo o contraseña incorrectos.");
        }

        credencial.setFechaUltimoLogin(LocalDateTime.now());
        credencialRepository.save(credencial);

        String rol = credencial.getRolAcceso() != null ? credencial.getRolAcceso() : "ROLE_USER";
        List<String> roles = List.of(rol);
        String token = jwtUtil.generarToken(credencial.getUsuarioId(), credencial.getCorreoAcceso(), roles);

        return IniciarSesionResponse.builder()
                .token(token)
                .usuarioId(credencial.getUsuarioId())
                .correo(credencial.getCorreoAcceso())
                .rol(rol)
                .expiracionMs(jwtUtil.getExpirationMs())
                .build();
    }

    // ── Cerrar sesión (revoca el jti; el JWT NO se almacena) ─────────────────

    @Override
    @Transactional
    public MensajeResponse cerrarSesion(CerrarSesionRequest request) {
        String token = request.getToken();

        if (!jwtUtil.esTokenValido(token)) {
            throw new TokenInvalidoException("El token proporcionado no es válido.");
        }

        revocar(jwtUtil.validarYObtenerClaims(token));
        return MensajeResponse.de("Sesión cerrada exitosamente.");
    }

    /** Registra el {@code jti} del token en la lista de revocación (idempotente). */
    @Transactional
    public void revocar(Claims claims) {
        if (claims == null || claims.getId() == null) {
            return;
        }
        // Purga entradas ya expiradas para que la tabla no crezca indefinidamente.
        tokenRevocadoRepository.deleteByExpiraEnBefore(LocalDateTime.now());

        if (tokenRevocadoRepository.existsByJti(claims.getId())) {
            return;
        }
        LocalDateTime expiraEn = claims.getExpiration() != null
                ? claims.getExpiration().toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime()
                : LocalDateTime.now().plusHours(24);
        tokenRevocadoRepository.save(TokenRevocado.builder()
                .jti(claims.getId())
                .expiraEn(expiraEn)
                .creadoEn(LocalDateTime.now())
                .build());
    }

    @Override
    public boolean estaRevocado(String jti) {
        return jti != null && !jti.isBlank() && tokenRevocadoRepository.existsByJti(jti);
    }

    // ── Autenticar JWT ────────────────────────────────────────────────────────

    @Override
    public AutenticarJWTResponse autenticarJWT(AutenticarJWTRequest request) {
        String token = request.getToken();

        if (!jwtUtil.esTokenValido(token)) {
            return AutenticarJWTResponse.builder().valido(false).build();
        }

        if (estaRevocado(jwtUtil.obtenerJti(token))) {
            return AutenticarJWTResponse.builder().valido(false).build();
        }

        return AutenticarJWTResponse.builder()
                .valido(true)
                .usuarioId(jwtUtil.obtenerUsuarioId(token))
                .correo(jwtUtil.obtenerCorreo(token))
                .roles(jwtUtil.obtenerRoles(token))
                .build();
    }

    // ── Cambiar correo ────────────────────────────────────────────────────────

    @Override
    @Transactional
    public MensajeResponse cambiarCorreo(CambiarCorreoRequest request) {
        Credencial credencial = credencialRepository
                .findByUsuarioId(request.getUsuarioId())
                .orElseThrow(() -> new CredencialNotFoundException(
                        "No se encontraron credenciales para el usuario " + request.getUsuarioId()));

        if (!passwordEncoder.matches(request.getContrasenaActual(), credencial.getContrasenaHash())) {
            throw new AutenticacionException("Contraseña incorrecta.");
        }

        if (credencialRepository.existsByCorreoAcceso(request.getNuevoCorreo())) {
            throw new CorreoDuplicadoException(
                    "El correo '" + request.getNuevoCorreo() + "' ya está en uso.");
        }

        credencial.setCorreoAcceso(request.getNuevoCorreo());
        credencialRepository.save(credencial);
        return MensajeResponse.de("Correo actualizado exitosamente.");
    }

    // ── Cambiar contraseña ────────────────────────────────────────────────────

    @Override
    @Transactional
    public MensajeResponse cambiarContrasena(CambiarContrasenaRequest request) {
        Credencial credencial = credencialRepository
                .findByUsuarioId(request.getUsuarioId())
                .orElseThrow(() -> new CredencialNotFoundException(
                        "No se encontraron credenciales para el usuario " + request.getUsuarioId()));

        if (!passwordEncoder.matches(request.getContrasenaActual(), credencial.getContrasenaHash())) {
            throw new AutenticacionException("Contraseña actual incorrecta.");
        }

        credencial.setContrasenaHash(passwordEncoder.encode(request.getNuevaContrasena()));
        credencialRepository.save(credencial);
        return MensajeResponse.de("Contraseña actualizada exitosamente.");
    }

    // ── Recuperar credenciales (genera token) ─────────────────────────────────

    @Override
    @Transactional
    public MensajeResponse recuperarCredenciales(RecuperarCredencialesRequest request) {
        Credencial credencial = credencialRepository
                .findByCorreoAcceso(request.getCorreo())
                .orElseThrow(() -> new CredencialNotFoundException(
                        "No existe una cuenta asociada a ese correo."));

        String codigo = generarCodigoAlfanumerico();

        TokenRecuperacion tokenRec = TokenRecuperacion.builder()
                .credencial(credencial)
                .codigoAlfanumerico(codigo)
                .expiracion(LocalDateTime.now().plusHours(2))
                .consumido(false)
                .build();

        tokenRecuperacionRepository.save(tokenRec);

        // No se revela el código en la respuesta (evita enumeración/fuga de secretos).
        // En producción se envía por correo electrónico.
        return MensajeResponse.de(
                "Código de recuperación generado y enviado al correo registrado. Válido por 2 horas.");
    }

    // ── Restablecer con token ─────────────────────────────────────────────────

    @Override
    @Transactional
    public MensajeResponse restablecerConToken(RestablecerConTokenRequest request) {
        TokenRecuperacion tokenRec = tokenRecuperacionRepository
                .buscarTokenActivo(request.getCodigo(), LocalDateTime.now())
                .orElseThrow(() -> new TokenInvalidoException(
                        "El código es inválido, ya fue usado o expiró."));

        Credencial credencial = tokenRec.getCredencial();
        credencial.setContrasenaHash(passwordEncoder.encode(request.getNuevaContrasena()));
        credencial.setCuentaBloqueada(false);
        credencialRepository.save(credencial);

        tokenRec.setConsumido(true);
        tokenRecuperacionRepository.save(tokenRec);

        return MensajeResponse.de("Contraseña restablecida exitosamente.");
    }

    // ── Inhabilitar credenciales ──────────────────────────────────────────────

    @Override
    @Transactional
    public MensajeResponse inhabilitarCredenciales(InhabilitarCredencialesRequest request) {
        Credencial credencial = credencialRepository
                .findByUsuarioId(request.getUsuarioId())
                .orElseThrow(() -> new CredencialNotFoundException(
                        "No se encontraron credenciales para el usuario " + request.getUsuarioId()));

        credencial.setCuentaBloqueada(true);
        credencialRepository.save(credencial);
        return MensajeResponse.de("Credenciales inhabilitadas. La cuenta ha sido bloqueada.");
    }

    // ── Utilitario interno ────────────────────────────────────────────────────

    private String generarCodigoAlfanumerico() {
        byte[] bytes = new byte[24];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
