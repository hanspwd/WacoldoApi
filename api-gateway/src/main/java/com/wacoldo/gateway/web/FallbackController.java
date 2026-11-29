package com.wacoldo.gateway.web;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Respuesta de fallback cuando el Circuit Breaker del gateway corta el circuito
 * (servicio destino caído, lento o con demasiados errores).
 */
@RestController
public class FallbackController {

    @RequestMapping("/fallback")
    public ResponseEntity<Map<String, Object>> fallback() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                "error", "Service Unavailable",
                "message", "El servicio solicitado no está disponible temporalmente. Intenta nuevamente en unos segundos."));
    }
}