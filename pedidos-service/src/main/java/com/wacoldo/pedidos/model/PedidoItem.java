package com.wacoldo.pedidos.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Línea de un pedido. El precio se congela al momento de la compra (snapshot),
 * calculado por el servidor a partir del catálogo autoritativo.
 */
@Embeddable
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PedidoItem {

    @Column(length = 40, nullable = false)
    private String codigo;

    @Column(length = 150)
    private String nombre;

    @Column(precision = 14, scale = 2)
    private BigDecimal precio;

    @Column(nullable = false)
    private int cantidad;

    @Column(length = 300)
    private String imagen;
}
