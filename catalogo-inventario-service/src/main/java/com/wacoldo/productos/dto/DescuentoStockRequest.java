package com.wacoldo.productos.dto;

import java.util.List;

/**
 * Solicitud interna de descuento de stock. Consumida por el servicio de pedidos
 * cuando se confirma una compra. El cliente del navegador nunca la invoca directamente.
 */
public record DescuentoStockRequest(List<Item> items) {

    public record Item(String codigo, int cantidad) {
    }
}
