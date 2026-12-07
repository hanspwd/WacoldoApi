package com.wacoldo.pedidos.client;

import java.math.BigDecimal;

/**
 * Vista reducida del producto devuelto por {@code catalogo-inventario-service}.
 * Solo los campos que necesita el cálculo de un pedido.
 */
public record CatalogoProducto(
        String codigo,
        String nombre,
        BigDecimal precio,
        int stock,
        String imagen
) {
}
