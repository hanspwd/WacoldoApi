package com.wacoldo.pagos.controller;

import com.wacoldo.pagos.model.Pago;
import com.wacoldo.pagos.service.PagoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PagoControllerTest {

    private final PagoService service = mock(PagoService.class);
    private MockMvc mockMvc;

    private static Pago pago() {
        return Pago.builder().id("PAG-1").pedidoId("WS-1").estado("PENDIENTE")
                .transaccionId("TX-1").moneda("CLP").build();
    }

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders.standaloneSetup(new PagoController(service)).build();
    }

    @Test
    void crearIntencion() throws Exception {
        when(service.crearIntencion(any())).thenReturn(pago());
        mockMvc.perform(post("/api/v1/pagos/intencion").contentType("application/json")
                        .content("{\"pedidoId\":\"WS-1\",\"metodoPago\":\"tarjeta\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void webhook() throws Exception {
        when(service.procesarWebhook(any())).thenReturn(pago());
        mockMvc.perform(post("/api/v1/pagos/webhook").contentType("application/json")
                        .content("{\"transaccionId\":\"TX-1\",\"aprobado\":true}"))
                .andExpect(status().isOk());
    }

    @Test
    void obtener() throws Exception {
        when(service.obtener("PAG-1")).thenReturn(pago());
        mockMvc.perform(get("/api/v1/pagos/PAG-1")).andExpect(status().isOk());
    }

    @Test
    void listarPorPedido() throws Exception {
        when(service.listarPorPedido("WS-1")).thenReturn(List.of());
        mockMvc.perform(get("/api/v1/pagos/pedido/WS-1")).andExpect(status().isOk());
    }

    @Test
    void listar() throws Exception {
        when(service.listar()).thenReturn(List.of());
        mockMvc.perform(get("/api/v1/pagos")).andExpect(status().isOk());
    }
}
