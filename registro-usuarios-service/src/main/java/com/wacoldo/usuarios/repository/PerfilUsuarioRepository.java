package com.wacoldo.usuarios.repository;

import com.wacoldo.usuarios.model.PerfilUsuario;
import com.wacoldo.usuarios.model.Rol;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PerfilUsuarioRepository extends JpaRepository<PerfilUsuario, Long> {

    Optional<PerfilUsuario> findByCorreo(String correo);

    List<PerfilUsuario> findByRol(Rol rol);
}
