package com.wacoldo.gateway.security;

import java.util.Date;
import java.util.List;

/** Claims relevantes del JWT ya validado. */
public record JwtPrincipal(Long userId, String correo, List<String> roles, Date expiration, String jti) {
}