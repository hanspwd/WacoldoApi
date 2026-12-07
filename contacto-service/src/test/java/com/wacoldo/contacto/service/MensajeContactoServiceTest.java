package com.wacoldo.contacto.service;

import com.wacoldo.contacto.dto.CrearMensajeRequest;
import com.wacoldo.contacto.exception.RecursoNoEncontradoException;
import com.wacoldo.contacto.model.MensajeContacto;
import com.wacoldo.contacto.repository.MensajeContactoRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MensajeContactoServiceTest {

    private final MensajeContactoRepository repository = mock(MensajeContactoRepository.class);
    private final MensajeContactoService service = new MensajeContactoService(repository);

    @Test
    void crearNormalizaTextoYCorreo() {
        when(repository.save(any(MensajeContacto.class))).thenAnswer(i -> i.getArgument(0));
        CrearMensajeRequest req = new CrearMensajeRequest();
        req.setNombre("  Ana  ");
        req.setCorreo("ANA@Duoc.CL");
        req.setContenido("  Hola  ");

        MensajeContacto creado = service.crear(req);

        assertThat(creado.getNombre()).isEqualTo("Ana");
        assertThat(creado.getCorreo()).isEqualTo("ana@duoc.cl");
        assertThat(creado.getComentario()).isEqualTo("Hola");
        assertThat(creado.getContenido()).isEqualTo("Hola");
        assertThat(creado.getAsunto()).isNotBlank();
        assertThat(creado.getId()).startsWith("TCK-");
    }

    @Test
    void crearUsaComentarioSiExiste() {
        when(repository.save(any(MensajeContacto.class))).thenAnswer(i -> i.getArgument(0));
        CrearMensajeRequest req = new CrearMensajeRequest();
        req.setNombre("Ana");
        req.setCorreo("ana@duoc.cl");
        req.setComentario("Comentario");
        req.setAsunto("Asunto custom");

        MensajeContacto creado = service.crear(req);

        assertThat(creado.getComentario()).isEqualTo("Comentario");
        assertThat(creado.getAsunto()).isEqualTo("Asunto custom");
    }

    @Test
    void listar() {
        when(repository.findAllByOrderByFechaDesc()).thenReturn(List.of());
        assertThat(service.listar()).isEmpty();
    }

    @Test
    void obtenerLanzaSiNoExiste() {
        when(repository.findById("TCK-1")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.obtener("TCK-1"))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void eliminarOk() {
        MensajeContacto m = MensajeContacto.builder().id("TCK-1").build();
        when(repository.findById("TCK-1")).thenReturn(Optional.of(m));
        service.eliminar("TCK-1");
    }
}
