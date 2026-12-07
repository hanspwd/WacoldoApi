package com.wacoldo.productos.controller;

import com.wacoldo.productos.model.Producto;
import com.wacoldo.productos.service.ProductoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProductoControllerTest {

    private final ProductoService service = mock(ProductoService.class);
    private MockMvc mockMvc;

    private static Producto producto() {
        return Producto.builder()
                .codigo("PRD-001").nombre("X").descripcion("d")
                .precio(new BigDecimal("1000")).stock(5).stockCritico(1)
                .categoria("Tecnología").imagen("/i.png").actualizadoEn("t")
                .build();
    }

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ProductoController(service)).build();
    }

    @Test
    void listar() throws Exception {
        when(service.listar()).thenReturn(List.of(producto()));
        mockMvc.perform(get("/api/v1/productos")).andExpect(status().isOk());
    }

    @Test
    void listarPorCategoria() throws Exception {
        when(service.listarPorCategoria(anyString())).thenReturn(List.of());
        mockMvc.perform(get("/api/v1/productos").param("categoria", "Ropa")).andExpect(status().isOk());
    }

    @Test
    void obtener() throws Exception {
        when(service.obtener("PRD-001")).thenReturn(producto());
        mockMvc.perform(get("/api/v1/productos/PRD-001")).andExpect(status().isOk());
    }

    @Test
    void crear() throws Exception {
        when(service.crear(any())).thenReturn(producto());
        mockMvc.perform(post("/api/v1/productos").contentType("application/json")
                        .content("{\"codigo\":\"PRD-001\",\"nombre\":\"X\",\"categoria\":\"Tecnología\",\"precio\":1000}"))
                .andExpect(status().isCreated());
    }

    @Test
    void actualizar() throws Exception {
        when(service.actualizar(eq("PRD-001"), any())).thenReturn(producto());
        mockMvc.perform(put("/api/v1/productos/PRD-001").contentType("application/json")
                        .content("{\"nombre\":\"X\",\"categoria\":\"Tecnología\",\"precio\":1000}"))
                .andExpect(status().isOk());
    }

    @Test
    void eliminar() throws Exception {
        mockMvc.perform(delete("/api/v1/productos/PRD-001")).andExpect(status().isNoContent());
    }

    @Test
    void descontarStock() throws Exception {
        when(service.descontarStock(any())).thenReturn(List.of());
        mockMvc.perform(post("/api/v1/productos/inventario/descontar-stock").contentType("application/json")
                        .content("{\"items\":[{\"codigo\":\"PRD-001\",\"cantidad\":1}]}"))
                .andExpect(status().isOk());
    }

    @Test
    void reponerStock() throws Exception {
        when(service.reponerStock(any())).thenReturn(List.of());
        mockMvc.perform(post("/api/v1/productos/inventario/reponer-stock").contentType("application/json")
                        .content("{\"items\":[{\"codigo\":\"PRD-001\",\"cantidad\":1}]}"))
                .andExpect(status().isOk());
    }
}
