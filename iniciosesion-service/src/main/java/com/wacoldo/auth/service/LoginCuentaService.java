package com.wacoldo.auth.service;

import com.wacoldo.auth.dto.*;

public interface LoginCuentaService {

    IniciarSesionResponse iniciarSesion(IniciarSesionRequest request);

    MensajeResponse cerrarSesion(CerrarSesionRequest request);

    AutenticarJWTResponse autenticarJWT(AutenticarJWTRequest request);

    /** Indica si el {@code jti} de un token está en la lista de revocación. */
    boolean estaRevocado(String jti);

    MensajeResponse cambiarCorreo(CambiarCorreoRequest request);

    MensajeResponse cambiarContrasena(CambiarContrasenaRequest request);

    MensajeResponse recuperarCredenciales(RecuperarCredencialesRequest request);

    MensajeResponse restablecerConToken(RestablecerConTokenRequest request);

    MensajeResponse inhabilitarCredenciales(InhabilitarCredencialesRequest request);

    MensajeResponse crearCredencial(CrearCredencialRequest request);
}
