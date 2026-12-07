package com.wacoldo.contacto.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * Petición del formulario público de contacto. Acepta tanto {@code comentario}
 * como {@code contenido} (el frontend envía ambos con el mismo texto).
 */
@Data
public class CrearMensajeRequest {

    @NotBlank
    private String nombre;

    @NotBlank
    @Email
    private String correo;

    private String asunto;

    private String comentario;

    private String contenido;
}
