package com.wacoldo.productos.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * Cuerpo de creación/edición de un producto del catálogo.
 */
@Data
public class ProductoRequestDTO {

    /** Solo se usa al crear si el código no viene por path. */
    private String codigo;

    @NotBlank
    private String nombre;

    private String descripcion;

    @NotNull
    @DecimalMin(value = "0.0", inclusive = true)
    private BigDecimal precio;

    @Min(0)
    private Integer stock;

    @Min(0)
    private Integer stockCritico;

    @NotBlank
    private String categoria;

    private String imagen;
}
