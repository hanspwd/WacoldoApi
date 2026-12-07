package com.wacoldo.pedidos.model;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "pedidos")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Pedido {

    @Id
    @Column(length = 60)
    private String id;

    /** Identidad confiable inyectada por el gateway (X-User-Id). */
    private Long clienteId;

    @Column(length = 120)
    private String clienteCorreo;

    @Column(length = 140)
    private String clienteNombre;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "pedidos_items", joinColumns = @JoinColumn(name = "pedido_id"))
    @Builder.Default
    private List<PedidoItem> items = new ArrayList<>();

    @Column(precision = 14, scale = 2)
    private BigDecimal subtotal;

    @Column(precision = 14, scale = 2)
    private BigDecimal descuento;

    private int porcentajeDescuento;

    @Column(length = 60)
    private String cupon;

    @Column(precision = 14, scale = 2)
    private BigDecimal total;

    @Column(length = 30)
    private String estado;

    @Column(length = 50)
    private String fechaCreacion;
}
