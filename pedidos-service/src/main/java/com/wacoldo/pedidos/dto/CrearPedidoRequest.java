package com.wacoldo.pedidos.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * Petición de creación de pedido desde el carrito.

 * <p>Solo viajan {@code codigo} y {@code cantidad}: el servidor re-consulta el precio
 * y el stock autoritativos en {@code catalogo-inventario-service}. Nunca se confía en
 * el precio enviado por el navegador.</p>
 */
@Data
public class CrearPedidoRequest {

    private String clienteCorreo;

    private String clienteNombre;

    private String cupon;

    @NotEmpty(message = "El pedido debe incluir al menos un ítem.")
    private List<Item> items;

    @Data
    public static class Item {
        private String codigo;
        private int cantidad;
    }
}
