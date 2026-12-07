package com.wacoldo.pedidos.controller;

import com.wacoldo.pedidos.model.Pedido;
import com.wacoldo.pedidos.service.PedidoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PedidoControllerTest {

    private final PedidoService service = mock(PedidoService.class);
    private MockMvc mockMvc;

    private static Pedido pedido() {
        return Pedido.builder()
                .id("WS-1").clienteId(1L).items(new ArrayList<>())
                .subtotal(BigDecimal.ZERO).descuento(BigDecimal.ZERO)
                .total(BigDecimal.ZERO).estado("CONFIRMADA").fechaCreacion("t")
                .build();
    }

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders.standaloneSetup(new PedidoController(service)).build();
    }

    @Test
    void crearParaCliente() throws Exception {
        when(service.crearPedido(anyLong(), any())).thenReturn(pedido());
        mockMvc.perform(post("/api/v1/pedidos/cliente").header("X-User-Id", "1")
                        .contentType("application/json").content("{\"items\":[{\"codigo\":\"PRD-001\",\"cantidad\":1}]}"))
                .andExpect(status().isCreated());
    }

    @Test
    void crear() throws Exception {
        when(service.crearPedido(anyLong(), any())).thenReturn(pedido());
        mockMvc.perform(post("/api/v1/pedidos")
                        .contentType("application/json").content("{\"items\":[{\"codigo\":\"PRD-001\",\"cantidad\":1}]}"))
                .andExpect(status().isCreated());
    }

    @Test
    void listarDelCliente() throws Exception {
        when(service.listarPorCliente(anyLong())).thenReturn(List.of());
        mockMvc.perform(get("/api/v1/pedidos/cliente").header("X-User-Id", "1")).andExpect(status().isOk());
    }

    @Test
    void listar() throws Exception {
        when(service.listar()).thenReturn(List.of());
        mockMvc.perform(get("/api/v1/pedidos")).andExpect(status().isOk());
    }

    @Test
    void obtener() throws Exception {
        when(service.obtener("WS-1")).thenReturn(pedido());
        mockMvc.perform(get("/api/v1/pedidos/WS-1")).andExpect(status().isOk());
    }

    @Test
    void confirmarPago() throws Exception {
        when(service.confirmarPago(anyString())).thenReturn(pedido());
        mockMvc.perform(post("/api/v1/pedidos/WS-1/confirmar")).andExpect(status().isOk());
    }

    @Test
    void cancelar() throws Exception {
        when(service.cancelar(anyString())).thenReturn(pedido());
        mockMvc.perform(post("/api/v1/pedidos/WS-1/cancelar")).andExpect(status().isOk());
    }
}
