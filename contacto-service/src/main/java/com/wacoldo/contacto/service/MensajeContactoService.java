package com.wacoldo.contacto.service;

import com.wacoldo.contacto.dto.CrearMensajeRequest;
import com.wacoldo.contacto.exception.RecursoNoEncontradoException;
import com.wacoldo.contacto.model.MensajeContacto;
import com.wacoldo.contacto.repository.MensajeContactoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * Lógica de los mensajes/tickets del formulario público de contacto.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MensajeContactoService {

    private final MensajeContactoRepository repository;

    @Transactional
    public MensajeContacto crear(CrearMensajeRequest request) {
        String texto = (request.getComentario() != null && !request.getComentario().isBlank())
                ? request.getComentario().trim()
                : (request.getContenido() != null ? request.getContenido().trim() : "");
        String asunto = (request.getAsunto() != null && !request.getAsunto().isBlank())
                ? request.getAsunto().trim()
                : "Solicitud de contacto web";

        MensajeContacto mensaje = MensajeContacto.builder()
                .id("TCK-" + (1000 + (System.currentTimeMillis() % 9000)))
                .nombre(request.getNombre().trim())
                .correo(request.getCorreo().trim().toLowerCase())
                .asunto(asunto)
                .comentario(texto)
                .contenido(texto)
                .fecha(Instant.now().toString())
                .estado("ABIERTO")
                .prioridad("NORMAL")
                .build();
        return repository.save(mensaje);
    }

    @Transactional(readOnly = true)
    public List<MensajeContacto> listar() {
        return repository.findAllByOrderByFechaDesc();
    }

    @Transactional(readOnly = true)
    public MensajeContacto obtener(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Mensaje de contacto no encontrado: " + id));
    }

    @Transactional
    public void eliminar(String id) {
        MensajeContacto mensaje = obtener(id);
        repository.delete(mensaje);
    }
}
