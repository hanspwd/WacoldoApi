package com.wacoldo.pagos.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * Notificación (webhook) del proveedor de pago con el resultado de la transacción.
 */
@Data
public class WebhookPagoRequest {

    @NotBlank
    private String transaccionId;

    @NotNull
    private Boolean aprobado;

    private String referencia;

    private String mensaje;
}
