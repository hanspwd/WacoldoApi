package com.wacoldo.auth.exception;

public class CredencialNotFoundException extends RuntimeException {

    public CredencialNotFoundException(String mensaje) {
        super(mensaje);
    }
}
