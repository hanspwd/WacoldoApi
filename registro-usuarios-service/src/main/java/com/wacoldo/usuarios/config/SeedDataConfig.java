package com.wacoldo.usuarios.config;

import java.time.LocalDateTime;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import com.wacoldo.usuarios.model.EstadoPerfil;
import com.wacoldo.usuarios.model.PerfilUsuario;
import com.wacoldo.usuarios.model.Rol;
import com.wacoldo.usuarios.repository.EstadoPerfilRepository;
import com.wacoldo.usuarios.repository.PerfilUsuarioRepository;
import com.wacoldo.usuarios.repository.RolRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Seed de roles, estados y perfiles alineado con las cuentas del frontend
 * (`WacoldoWeb/src/data/users.ts`). En una BD nueva, los perfiles quedan con
 * ids 1..3, coincidiendo con los usuarioId del seed de iniciosesion-service.
 *
 * Solo corre fuera del perfil `test` y si la tabla de perfiles está vacía.
 */
@Component
@Profile("!test")
@RequiredArgsConstructor
@Slf4j
public class SeedDataConfig implements CommandLineRunner {

    private final RolRepository rolRepository;
    private final EstadoPerfilRepository estadoPerfilRepository;
    private final PerfilUsuarioRepository perfilRepository;

    @Override
    public void run(String... args) {
        Rol superAdmin = ensureRol("SUPER_ADMIN", "Super administrador de la plataforma");
        Rol admin = ensureRol("ADMIN", "Administrador de tienda");
        Rol vendedor = ensureRol("VENDEDOR", "Vendedor de tienda");
        ensureRol("CLIENTE", "Cliente de la tienda");
        EstadoPerfil activo = ensureEstado("ACTIVO");

        if (perfilRepository.count() > 0) {
            return;
        }

        seed("Super-Admin", "superadmin@duoc.cl", superAdmin, activo);
        seed("Admin", "admin@duoc.cl", admin, activo);
        seed("Vendedor", "vendedor@duoc.cl", vendedor, activo);
    }

    private Rol ensureRol(String nombre, String descripcion) {
        return rolRepository.findByNombre(nombre)
                .orElseGet(() -> rolRepository.save(Rol.builder().nombre(nombre).descripcion(descripcion).build()));
    }

    private EstadoPerfil ensureEstado(String nombre) {
        return estadoPerfilRepository.findByNombre(nombre)
                .orElseGet(() -> estadoPerfilRepository.save(EstadoPerfil.builder().nombre(nombre).build()));
    }

    private void seed(String nombre, String correo, Rol rol, EstadoPerfil estado) {
        perfilRepository.save(PerfilUsuario.builder()
                .nombre(nombre)
                .correo(correo)
                .rol(rol)
                .estadoPerfil(estado)
                .fechaCreacion(LocalDateTime.now())
                .build());
        log.info("Seed de perfil creado para {} ({})", correo, rol.getNombre());
    }
}