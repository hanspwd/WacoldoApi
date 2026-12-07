package com.wacoldo.pagos.model;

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
 * Transacción de pago asociada a un pedido.
 *
 * <p>pagos-service actúa como capa anti-corrupción (ACL) sobre un Proveedor de
 * Servicios de Pago (PSP): NUNCA almacena datos de tarjeta; solo el resultado y la
 * referencia de la transacción emitida por el proveedor.</p>
 */
@Entity
@Table(name = "pagos")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Pago {

    @Id
    @Column(length = 60)
    private String id;

    @Column(length = 60, nullable = false)
    private String pedidoId;

    @Column(precision = 14, scale = 2)
    private BigDecimal monto;

    @Column(length = 10)
    private String moneda;

    /** PENDIENTE | APROBADO | RECHAZADO */
    @Column(length = 30)
    private String estado;

    @Column(length = 40)
    private String proveedor;

    @Column(length = 80)
    private String transaccionId;

    @Column(length = 40)
    private String metodoPago;

    @Column(length = 300)
    private String mensaje;

    @Column(length = 400)
    private String urlPago;

    @Column(length = 50)
    private String fechaCreacion;

    @Column(length = 50)
    private String fechaActualizacion;
}
