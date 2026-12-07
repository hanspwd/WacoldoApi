package com.wacoldo.pagos.service;

import java.math.BigDecimal;

/**
 * Capa anti-corrupción (ACL) sobre un Proveedor de Servicios de Pago (PSP).
 *
 * <p>Implementaciones reales (Transbank / MercadoPago / Stripe) se agregan sin tocar
 * la lógica de pedidos. pagos-service NUNCA ve ni almacena datos de tarjeta.</p>
 */
public interface ProveedorPago {

    /** Nombre del proveedor (ej: SIMULADO, TRANSBANK, MERCADOPAGO). */
    String nombre();

    /** Crea una intención de pago en el PSP y devuelve la referencia de la transacción. */
    Intencion resultado(String pagoId, BigDecimal monto, String moneda);

    record Intencion(String transaccionId, String urlPago, String estado) {
    }
}
