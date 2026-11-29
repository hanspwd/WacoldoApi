package com.wacoldo.auth.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.wacoldo.auth.model.Credencial;
import com.wacoldo.auth.repository.CredencialRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Seed de credenciales alineado EXACTAMENTE con las cuentas de prueba del frontend
 * (`WacoldoWeb/src/data/users.ts`):
 *
 *  - superadmin@duoc.cl / super123  -> ROLE_SUPER_ADMIN (usuarioId 1)
 *  - admin@duoc.cl      / admin123  -> ROLE_ADMIN       (usuarioId 2)
 *  - vendedor@duoc.cl   / vende123  -> ROLE_VENDEDOR    (usuarioId 3)
 *
 * Los clientes NO se siembran: se autorregistran desde `/registro` de la tienda.
 * Solo corre en perfiles distintos de `test` y únicamente si la tabla está vacía.
 */
@Component
@Profile("!test")
@RequiredArgsConstructor
@Slf4j
public class SeedDataConfig implements CommandLineRunner {

    private final CredencialRepository credencialRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (credencialRepository.count() > 0) {
            return;
        }
        seed(1L, "superadmin@duoc.cl", "super123", "ROLE_SUPER_ADMIN");
        seed(2L, "admin@duoc.cl", "admin123", "ROLE_ADMIN");
        seed(3L, "vendedor@duoc.cl", "vende123", "ROLE_VENDEDOR");
    }

    private void seed(Long usuarioId, String correo, String contrasena, String rol) {
        if (credencialRepository.existsByCorreoAcceso(correo)) {
            return;
        }
        credencialRepository.save(Credencial.builder()
                .usuarioId(usuarioId)
                .correoAcceso(correo)
                .contrasenaHash(passwordEncoder.encode(contrasena))
                .cuentaBloqueada(false)
                .rolAcceso(rol)
                .build());
        log.info("Seed de credencial creada para {} ({})", correo, rol);
    }
}