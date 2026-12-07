package com.wacoldo.contacto.controller;

import com.wacoldo.contacto.model.MensajeContacto;
import com.wacoldo.contacto.service.MensajeContactoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class MensajeContactoControllerTest {

    private final MensajeContactoService service = mock(MensajeContactoService.class);
    private MockMvc mockMvc;

    private static MensajeContacto mensaje() {
        return MensajeContacto.builder().id("TCK-1").nombre("A").correo("a@a.cl")
                .comentario("c").contenido("c").fecha("t").estado("ABIERTO").build();
    }

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders.standaloneSetup(new MensajeContactoController(service)).build();
    }

    @Test
    void crear() throws Exception {
        when(service.crear(any())).thenReturn(mensaje());
        mockMvc.perform(post("/api/v1/contacto/mensajes").contentType("application/json")
                        .content("{\"nombre\":\"A\",\"correo\":\"a@a.cl\",\"comentario\":\"x\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void listar() throws Exception {
        when(service.listar()).thenReturn(List.of());
        mockMvc.perform(get("/api/v1/contacto/mensajes")).andExpect(status().isOk());
    }

    @Test
    void obtener() throws Exception {
        when(service.obtener("TCK-1")).thenReturn(mensaje());
        mockMvc.perform(get("/api/v1/contacto/mensajes/TCK-1")).andExpect(status().isOk());
    }

    @Test
    void eliminar() throws Exception {
        mockMvc.perform(delete("/api/v1/contacto/mensajes/TCK-1")).andExpect(status().isNoContent());
    }
}
