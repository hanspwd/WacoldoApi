package com.wacoldo.usuarios.controller;

import com.wacoldo.usuarios.dto.ModificarUsuarioDTO;
import com.wacoldo.usuarios.dto.RegistroUsuarioDTO;
import com.wacoldo.usuarios.dto.ConfigurarPermisosDTO;
import com.wacoldo.usuarios.model.EstadoPerfil;
import com.wacoldo.usuarios.model.Permiso;
import com.wacoldo.usuarios.model.PerfilUsuario;
import com.wacoldo.usuarios.model.Rol;
import com.wacoldo.usuarios.exception.RecursoNoEncontradoException;
import com.wacoldo.usuarios.repository.EstadoPerfilRepository;
import com.wacoldo.usuarios.repository.PermisoRepository;
import com.wacoldo.usuarios.repository.RolRepository;
import com.wacoldo.usuarios.service.RegistroUsuarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final RegistroUsuarioService service;
    private final RolRepository rolRepository;
    private final PermisoRepository permisoRepository;
    private final EstadoPerfilRepository estadoPerfilRepository;

    @PostMapping("/registro")
    public ResponseEntity<PerfilUsuario> registrar(@Valid @RequestBody RegistroUsuarioDTO dto) {
        PerfilUsuario perfil = buildPerfilDesdeRegistroDTO(dto);
        PerfilUsuario creado = service.registrarCuenta(perfil, dto.getContrasenaInicial());
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @PutMapping("/{id}")
    public ResponseEntity<PerfilUsuario> modificar(
            @PathVariable Long id,
            @Valid @RequestBody ModificarUsuarioDTO dto) {
        PerfilUsuario datosNuevos = buildPerfilDesdeModificarDTO(dto);
        return ResponseEntity.ok(service.modificarDatosUsuario(id, datosNuevos));
    }

    /** Edición por correo (contrato usado por WacoldoWeb, que identifica al usuario por correo). */
    @PutMapping("/por-correo/{correo}")
    public ResponseEntity<PerfilUsuario> modificarPorCorreo(
            @PathVariable String correo,
            @Valid @RequestBody ModificarUsuarioDTO dto) {
        PerfilUsuario existente = service.buscarPorCorreo(correo);
        PerfilUsuario datosNuevos = buildPerfilDesdeModificarDTO(dto);
        return ResponseEntity.ok(service.modificarDatosUsuario(existente.getId(), datosNuevos));
    }

    @GetMapping
    public ResponseEntity<List<PerfilUsuario>> listarTodos() {
        return ResponseEntity.ok(service.listarUsuarios());
    }

    /**
     * Listado consolidado de personal administrativo y clientes.
     * Contrato consumido por WacoldoWeb (recursoPrincipal de ms-usuarios-roles).
     */
    @GetMapping("/personal-y-clientes")
    public ResponseEntity<List<PerfilUsuario>> listarPersonalYClientes() {
        return ResponseEntity.ok(service.listarUsuarios());
    }

    @GetMapping("/rol/{rolId}")
    public ResponseEntity<List<PerfilUsuario>> listarPorRol(@PathVariable Long rolId) {
        Rol rol = rolRepository.findById(rolId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Rol no encontrado con ID: " + rolId));
        return ResponseEntity.ok(service.listarPorRol(rol));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PerfilUsuario> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(service.buscarPorId(id));
    }

    @GetMapping("/correo/{correo}")
    public ResponseEntity<PerfilUsuario> buscarPorCorreo(@PathVariable String correo) {
        return ResponseEntity.ok(service.buscarPorCorreo(correo));
    }

    @PutMapping("/{id}/permisos")
    public ResponseEntity<Boolean> configurarPermisos(
            @PathVariable Long id,
            @Valid @RequestBody ConfigurarPermisosDTO dto) {
        List<Permiso> permisos = dto.getPermisoIds().stream()
                .map(pid -> permisoRepository.findById(pid)
                        .orElseThrow(() -> new RecursoNoEncontradoException("Permiso no encontrado con ID: " + pid)))
                .collect(Collectors.toList());
        return ResponseEntity.ok(service.configurarPermisos(id, permisos));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Boolean> eliminar(@PathVariable Long id) {
        return ResponseEntity.ok(service.eliminarUsuario(id));
    }

    private PerfilUsuario buildPerfilDesdeRegistroDTO(RegistroUsuarioDTO dto) {
        PerfilUsuario.PerfilUsuarioBuilder builder = PerfilUsuario.builder()
                .run(dto.getRun())
                .nombre(dto.getNombre())
                .apellidos(dto.getApellidos())
                .correo(dto.getCorreo())
                .telefono(dto.getTelefono())
                .fechaNacimiento(dto.getFechaNacimiento())
                .region(dto.getRegion())
                .comuna(dto.getComuna())
                .direccion(dto.getDireccion());
        aplicarRolYEstado(builder, dto.getRol(), dto.getRolId(), dto.getEstadoPerfilId(), true);
        return builder.build();
    }

    private PerfilUsuario buildPerfilDesdeModificarDTO(ModificarUsuarioDTO dto) {
        PerfilUsuario.PerfilUsuarioBuilder builder = PerfilUsuario.builder()
                .run(dto.getRun())
                .nombre(dto.getNombre())
                .apellidos(dto.getApellidos())
                .correo(dto.getCorreo())
                .telefono(dto.getTelefono())
                .fechaNacimiento(dto.getFechaNacimiento())
                .region(dto.getRegion())
                .comuna(dto.getComuna())
                .direccion(dto.getDireccion());
        aplicarRolYEstado(builder, dto.getRol(), dto.getRolId(), dto.getEstadoPerfilId(), false);
        return builder.build();
    }

    private void aplicarRolYEstado(PerfilUsuario.PerfilUsuarioBuilder builder, String rolNombre,
                                   Long rolId, Long estadoPerfilId, boolean aplicarDefaults) {
        if (rolNombre != null && !rolNombre.isBlank()) {
            String norm = rolNombre.startsWith("ROLE_") ? rolNombre.substring(5) : rolNombre;
            rolRepository.findByNombre(norm).ifPresent(builder::rol);
        } else if (rolId != null) {
            Rol rol = rolRepository.findById(rolId)
                    .orElseThrow(() -> new RecursoNoEncontradoException("Rol no encontrado con ID: " + rolId));
            builder.rol(rol);
        } else if (aplicarDefaults) {
            rolRepository.findByNombre("CLIENTE").ifPresent(builder::rol);
        }

        if (estadoPerfilId != null) {
            EstadoPerfil estado = estadoPerfilRepository.findById(estadoPerfilId)
                    .orElseThrow(() -> new RecursoNoEncontradoException(
                            "EstadoPerfil no encontrado con ID: " + estadoPerfilId));
            builder.estadoPerfil(estado);
        } else if (aplicarDefaults) {
            estadoPerfilRepository.findByNombre("ACTIVO").ifPresent(builder::estadoPerfil);
        }
    }
}
