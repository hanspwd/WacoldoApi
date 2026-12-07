package com.wacoldo.contacto.controller;

import com.wacoldo.contacto.dto.CrearMensajeRequest;
import com.wacoldo.contacto.model.MensajeContacto;
import com.wacoldo.contacto.service.MensajeContactoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * API de contacto (`/api/v1/contacto`). El {@code POST /mensajes} es público
 * (formulario del sitio); el resto requiere autenticación (RBAC en el gateway).
 */
@RestController
@RequestMapping("/api/v1/contacto")
@RequiredArgsConstructor
public class MensajeContactoController {

    private final MensajeContactoService service;

    @PostMapping("/mensajes")
    public ResponseEntity<MensajeContacto> crear(@Valid @RequestBody CrearMensajeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.crear(request));
    }

    @GetMapping("/mensajes")
    public ResponseEntity<List<MensajeContacto>> listar() {
        return ResponseEntity.ok(service.listar());
    }

    @GetMapping("/mensajes/{id}")
    public ResponseEntity<MensajeContacto> obtener(@PathVariable String id) {
        return ResponseEntity.ok(service.obtener(id));
    }

    @DeleteMapping("/mensajes/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable String id) {
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
