package com.wacoldo.productos.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Producto del catálogo e inventario de Wacoldo Store.
 *
 * <p>El contrato JSON es idéntico al tipo {@code Producto} de WacoldoWeb
 * ({@code WacoldoWeb/src/types/index.ts}) para que el frontend lo consuma sin transformaciones.</p>
 */
@Entity
@Table(name = "productos")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Producto {

    @Id
    @Column(length = 40)
    private String codigo;

    @Column(nullable = false, length = 150)
    private String nombre;

    @Column(length = 1000)
    private String descripcion;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal precio;

    @Column(nullable = false)
    private int stock;

    @Column(nullable = false)
    private int stockCritico;

    @Column(nullable = false, length = 80)
    private String categoria;

    @Column(length = 300)
    private String imagen;

    @Column(length = 50)
    private String actualizadoEn;
}
