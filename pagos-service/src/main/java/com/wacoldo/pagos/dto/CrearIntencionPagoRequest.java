package com.wacoldo.pagos.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * Solicitud de creación de una intención de pago para un pedido.
 * El monto NO viaja desde el cliente: se toma del pedido autoritativo.
 */
@Data
public class CrearIntencionPagoRequest {

    @NotBlank
    private String pedidoId;

    private String metodoPago;

    private String proveedor;
}
