package com.wacoldo.usuarios.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class ModificarUsuarioDTO {

    @NotBlank(message = "El nombre es obligatorio")
    private String nombre;

    @Email(message = "Correo inválido")
    @NotBlank(message = "El correo es obligatorio")
    private String correo;

    private String telefono;

    private Long rolId;

    private Long estadoPerfilId;
}
