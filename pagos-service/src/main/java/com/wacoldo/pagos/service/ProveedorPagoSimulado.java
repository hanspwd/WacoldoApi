package com.wacoldo.pagos.service;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Implementación simulada del PSP para desarrollo/MVP. Genera una transacción
 * pendiente y una URL de checkout ficticia; el resultado se confirma por webhook.
 */
@Component
public class ProveedorPagoSimulado implements ProveedorPago {

    @Override
    public String nombre() {
        return "SIMULADO";
    }

    @Override
    public Intencion resultado(String pagoId, BigDecimal monto, String moneda) {
        String transaccionId = "TX-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
        String urlPago = "https://psp-simulado.local/checkout/" + transaccionId;
        return new Intencion(transaccionId, urlPago, "PENDIENTE");
    }
}
