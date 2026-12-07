package com.wacoldo.contacto.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Mensaje/ticket del formulario público de contacto. El contrato JSON es compatible
 * con el tipo {@code MensajeContacto} de WacoldoWeb.
 */
@Entity
@Table(name = "mensajes_contacto")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MensajeContacto {

    @Id
    @Column(length = 40)
    private String id;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(nullable = false, length = 120)
    private String correo;

    @Column(length = 200)
    private String asunto;

    @Column(length = 2000)
    private String comentario;

    @Column(length = 2000)
    private String contenido;

    @Column(length = 50)
    private String fecha;

    @Column(length = 30)
    private String estado;

    @Column(length = 20)
    private String prioridad;
}
