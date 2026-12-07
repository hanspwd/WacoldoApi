package com.wacoldo.pedidos.service;

import com.wacoldo.pedidos.client.CatalogoClient;
import com.wacoldo.pedidos.client.CatalogoProducto;
import com.wacoldo.pedidos.dto.CrearPedidoRequest;
import com.wacoldo.pedidos.exception.RecursoNoEncontradoException;
import com.wacoldo.pedidos.model.Pedido;
import com.wacoldo.pedidos.model.PedidoItem;
import com.wacoldo.pedidos.repository.PedidoRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PedidoServiceTest {

    private final PedidoRepository repository = mock(PedidoRepository.class);
    private final CatalogoClient catalogo = mock(CatalogoClient.class);
    private final PedidoService service = new PedidoService(repository, catalogo);

    private CrearPedidoRequest request(String cupon, String codigo, int cantidad) {
        CrearPedidoRequest.Item item = new CrearPedidoRequest.Item();
        item.setCodigo(codigo);
        item.setCantidad(cantidad);
        CrearPedidoRequest req = new CrearPedidoRequest();
        req.setCupon(cupon);
        req.setItems(List.of(item));
        return req;
    }

    @Test
    void crearPedidoCalculaTotalConCupon() {
        when(catalogo.obtener("PRD-001"))
                .thenReturn(new CatalogoProducto("PRD-001", "Auris", new BigDecimal("1000"), 10, "/img/x.png"));
        when(repository.save(any(Pedido.class))).thenAnswer(i -> i.getArgument(0));
        doNothing().when(catalogo).descontarStock(any());

        Pedido pedido = service.crearPedido(7L, request("DUOC10", "PRD-001", 2));

        assertThat(pedido.getClienteId()).isEqualTo(7L);
        assertThat(pedido.getSubtotal()).isEqualByComparingTo("2000");
        assertThat(pedido.getPorcentajeDescuento()).isEqualTo(10);
        assertThat(pedido.getDescuento()).isEqualByComparingTo("200");
        assertThat(pedido.getTotal()).isEqualByComparingTo("1800");
        assertThat(pedido.getEstado()).isEqualTo("CONFIRMADA");
        assertThat(pedido.getId()).startsWith("WS-");
    }

    @Test
    void crearPedidoProductoNoEncontrado() {
        when(catalogo.obtener("X")).thenReturn(null);
        assertThatThrownBy(() -> service.crearPedido(1L, request(null, "X", 1)))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void crearPedidoStockInsuficiente() {
        when(catalogo.obtener("PRD-001"))
                .thenReturn(new CatalogoProducto("PRD-001", "Auris", new BigDecimal("1000"), 1, "/img/x.png"));
        assertThatThrownBy(() -> service.crearPedido(1L, request(null, "PRD-001", 5)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void crearPedidoItemsVaciosLanza() {
        CrearPedidoRequest req = new CrearPedidoRequest();
        req.setItems(List.of());
        assertThatThrownBy(() -> service.crearPedido(1L, req))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void crearPedidoItemInvalidoLanza() {
        CrearPedidoRequest.Item item = new CrearPedidoRequest.Item();
        item.setCodigo("");
        item.setCantidad(0);
        CrearPedidoRequest req = new CrearPedidoRequest();
        req.setItems(List.of(item));
        assertThatThrownBy(() -> service.crearPedido(1L, req))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void listarYlistarPorCliente() {
        when(repository.findAllByOrderByFechaCreacionDesc()).thenReturn(List.of());
        when(repository.findByClienteIdOrderByFechaCreacionDesc(3L)).thenReturn(List.of());
        assertThat(service.listar()).isEmpty();
        assertThat(service.listarPorCliente(3L)).isEmpty();
    }

    @Test
    void obtenerLanzaSiNoExiste() {
        when(repository.findById("WS-000000")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.obtener("WS-000000"))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void confirmarPagoMarcaPagado() {
        Pedido p = Pedido.builder().id("WS-1").estado("CONFIRMADA").items(new ArrayList<>()).build();
        when(repository.findById("WS-1")).thenReturn(Optional.of(p));
        when(repository.save(any(Pedido.class))).thenAnswer(i -> i.getArgument(0));
        Pedido r = service.confirmarPago("WS-1");
        assertThat(r.getEstado()).isEqualTo("PAGADO");
        verify(repository).save(any(Pedido.class));
    }

    @Test
    void confirmarPagoEsIdempotente() {
        Pedido p = Pedido.builder().id("WS-1").estado("PAGADO").items(new ArrayList<>()).build();
        when(repository.findById("WS-1")).thenReturn(Optional.of(p));
        Pedido r = service.confirmarPago("WS-1");
        assertThat(r.getEstado()).isEqualTo("PAGADO");
        verify(repository, never()).save(any(Pedido.class));
    }

    @Test
    void cancelarMarcaCanceladaYReponeStock() {
        Pedido p = Pedido.builder().id("WS-1").estado("CONFIRMADA")
                .items(new ArrayList<>(List.of(PedidoItem.builder().codigo("PRD-001").cantidad(1).build())))
                .build();
        when(repository.findById("WS-1")).thenReturn(Optional.of(p));
        when(repository.save(any(Pedido.class))).thenAnswer(i -> i.getArgument(0));
        doNothing().when(catalogo).reponerStock(any());
        Pedido r = service.cancelar("WS-1");
        assertThat(r.getEstado()).isEqualTo("CANCELADA");
        verify(catalogo).reponerStock(any());
    }

    @Test
    void cancelarEsIdempotente() {
        Pedido p = Pedido.builder().id("WS-1").estado("CANCELADA").items(new ArrayList<>()).build();
        when(repository.findById("WS-1")).thenReturn(Optional.of(p));
        Pedido r = service.cancelar("WS-1");
        assertThat(r.getEstado()).isEqualTo("CANCELADA");
        verify(catalogo, never()).reponerStock(any());
    }

    @Test
    void cancelarPedidoPagadoLanza() {
        Pedido p = Pedido.builder().id("WS-1").estado("PAGADO").items(new ArrayList<>()).build();
        when(repository.findById("WS-1")).thenReturn(Optional.of(p));
        assertThatThrownBy(() -> service.cancelar("WS-1")).isInstanceOf(IllegalStateException.class);
    }
}
