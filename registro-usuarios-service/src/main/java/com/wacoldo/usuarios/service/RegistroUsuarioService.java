package com.wacoldo.usuarios.service;

import com.wacoldo.usuarios.exception.CorreoDuplicadoException;
import com.wacoldo.usuarios.exception.RecursoNoEncontradoException;
import com.wacoldo.usuarios.exception.TelefonoDuplicadoException;
import com.wacoldo.usuarios.model.Permiso;
import com.wacoldo.usuarios.model.PerfilUsuario;
import com.wacoldo.usuarios.model.Rol;
import com.wacoldo.usuarios.repository.PerfilUsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class RegistroUsuarioService {

    private final PerfilUsuarioRepository repository;
    private final RestTemplate restTemplate;

    @org.springframework.beans.factory.annotation.Value("${app.services.iniciosesion-url:http://localhost:8086}")
    private String iniciosesionUrl = "http://localhost:8086";

    @Transactional
    public PerfilUsuario registrarCuenta(PerfilUsuario perfilUsuario, String contrasenaInicial) {
        repository.findByCorreo(perfilUsuario.getCorreo())
                .ifPresent(u -> {
                    throw new CorreoDuplicadoException("El correo ya está registrado: " + perfilUsuario.getCorreo());
                });

        if (perfilUsuario.getTelefono() != null && !perfilUsuario.getTelefono().isBlank()) {
            validarTelefonoNoDuplicado(perfilUsuario.getTelefono(), null);
        }

        perfilUsuario.setFechaCreacion(LocalDateTime.now());
        PerfilUsuario guardado = repository.save(perfilUsuario);

        String rolNombre = perfilUsuario.getRol() != null ? "ROLE_" + perfilUsuario.getRol().getNombre() : "ROLE_USER";

        Map<String, Object> request = new HashMap<>();
        request.put("usuarioId", guardado.getId());
        request.put("correo", perfilUsuario.getCorreo());
        request.put("contrasena", contrasenaInicial);
        request.put("rol", rolNombre);

        String url = iniciosesionUrl + "/api/v1/auth/credencial";
        try {
            restTemplate.postForEntity(url, request, String.class);
        } catch (Exception e) {
            log.error("Error al crear credenciales en iniciosesion-service", e);
            throw new RuntimeException("Error al crear credenciales de acceso: " + e.getMessage());
        }

        return guardado;
    }

    @Transactional
    public PerfilUsuario modificarDatosUsuario(Long id, PerfilUsuario datosNuevos) {
        PerfilUsuario existente = buscarPorId(id);

        if (datosNuevos.getTelefono() != null && !datosNuevos.getTelefono().isBlank()
                && !datosNuevos.getTelefono().equals(existente.getTelefono())) {
            validarTelefonoNoDuplicado(datosNuevos.getTelefono(), id);
        }

        existente.setNombre(datosNuevos.getNombre());
        existente.setTelefono(datosNuevos.getTelefono());
        existente.setRun(datosNuevos.getRun());
        existente.setApellidos(datosNuevos.getApellidos());
        existente.setFechaNacimiento(datosNuevos.getFechaNacimiento());
        existente.setRegion(datosNuevos.getRegion());
        existente.setComuna(datosNuevos.getComuna());
        existente.setDireccion(datosNuevos.getDireccion());

        if (!existente.getCorreo().equals(datosNuevos.getCorreo())) {
            repository.findByCorreo(datosNuevos.getCorreo())
                    .ifPresent(u -> {
                        throw new CorreoDuplicadoException("El correo ya está en uso: " + datosNuevos.getCorreo());
                    });
            existente.setCorreo(datosNuevos.getCorreo());
        }

        if (datosNuevos.getRol() != null) {
            existente.setRol(datosNuevos.getRol());
        }

        if (datosNuevos.getEstadoPerfil() != null) {
            existente.setEstadoPerfil(datosNuevos.getEstadoPerfil());
        }

        return repository.save(existente);
    }

    @Transactional(readOnly = true)
    public List<PerfilUsuario> listarUsuarios() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public List<PerfilUsuario> listarPorRol(Rol rolUsuario) {
        return repository.findByRol(rolUsuario);
    }

    @Transactional(readOnly = true)
    public PerfilUsuario buscarPorId(Long usuarioId) {
        return repository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado con ID: " + usuarioId));
    }

    @Transactional(readOnly = true)
    public PerfilUsuario buscarPorCorreo(String correo) {
        return repository.findByCorreo(correo)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado con correo: " + correo));
    }

    @Transactional
    public Boolean configurarPermisos(Long usuarioId, List<Permiso> nuevosPermisos) {
        PerfilUsuario usuario = buscarPorId(usuarioId);
        usuario.getPermisos().clear();
        usuario.getPermisos().addAll(nuevosPermisos);
        repository.save(usuario);
        return true;
    }

    @Transactional
    public Boolean eliminarUsuario(Long usuarioId) {
        PerfilUsuario usuario = buscarPorId(usuarioId);
        repository.delete(usuario);
        return true;
    }

    private String normalizarTelefono(String telefono) {
        String soloDigitos = telefono.replaceAll("\\D", "");
        if (soloDigitos.startsWith("56")) {
            if (soloDigitos.length() > 2) {
                soloDigitos = soloDigitos.substring(2);
            }
        }
        return soloDigitos;
    }

    private boolean mismoTelefonoNormalizado(String telefono1, String telefono2) {
        if (telefono2 == null) return false;
        String norm1 = normalizarTelefono(telefono1);
        String norm2 = normalizarTelefono(telefono2);
        return norm1.equals(norm2);
    }

    private void validarTelefonoNoDuplicado(String telefono, Long excluirId) {
        @SuppressWarnings("unused")
        String normalizado = normalizarTelefono(telefono);

        List<PerfilUsuario> todos = repository.findAll();
        for (PerfilUsuario u : todos) {
            if (excluirId != null && u.getId().equals(excluirId)) continue;
            if (mismoTelefonoNormalizado(telefono, u.getTelefono())) {
                throw new TelefonoDuplicadoException("El teléfono ya está registrado por otro usuario.");
            }
        }
    }

}
