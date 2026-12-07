package com.wacoldo.pagos.service;

import com.wacoldo.pagos.client.PedidoClient;
import com.wacoldo.pagos.client.PedidoClient.PedidoResumen;
import com.wacoldo.pagos.dto.CrearIntencionPagoRequest;
import com.wacoldo.pagos.dto.WebhookPagoRequest;
import com.wacoldo.pagos.exception.RecursoNoEncontradoException;
import com.wacoldo.pagos.model.Pago;
import com.wacoldo.pagos.repository.PagoRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PagoServiceTest {

    private final PagoRepository repository = mock(PagoRepository.class);
    private final PedidoClient pedidoClient = mock(PedidoClient.class);
    private final ProveedorPago proveedor = mock(ProveedorPago.class);
    private final PagoService service = new PagoService(repository, pedidoClient, proveedor);

    private CrearIntencionPagoRequest intencion(String pedidoId) {
        CrearIntencionPagoRequest r = new CrearIntencionPagoRequest();
        r.setPedidoId(pedidoId);
        r.setMetodoPago("tarjeta");
        return r;
    }

    private WebhookPagoRequest webhook(String tx, boolean aprobado) {
        WebhookPagoRequest r = new WebhookPagoRequest();
        r.setTransaccionId(tx);
        r.setAprobado(aprobado);
        r.setMensaje("test");
        return r;
    }

    @Test
    void crearIntencionOk() {
        when(pedidoClient.obtener("WS-1"))
                .thenReturn(new PedidoResumen("WS-1", "CONFIRMADA", new BigDecimal("1800"), List.of()));
        when(proveedor.nombre()).thenReturn("SIMULADO");
        when(proveedor.resultado(anyString(), any(), anyString()))
                .thenReturn(new ProveedorPago.Intencion("TX-1", "https://x", "PENDIENTE"));
        when(repository.save(any(Pago.class))).thenAnswer(i -> i.getArgument(0));

        Pago pago = service.crearIntencion(intencion("WS-1"));

        assertThat(pago.getEstado()).isEqualTo("PENDIENTE");
        assertThat(pago.getMonto()).isEqualByComparingTo("1800");
        assertThat(pago.getTransaccionId()).isEqualTo("TX-1");
        assertThat(pago.getPedidoId()).isEqualTo("WS-1");
        assertThat(pago.getId()).startsWith("PAG-");
    }

    @Test
    void crearIntencionPedidoNoExiste() {
        when(pedidoClient.obtener("X")).thenReturn(null);
        assertThatThrownBy(() -> service.crearIntencion(intencion("X")))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void crearIntencionPedidoPagado() {
        when(pedidoClient.obtener("WS-1"))
                .thenReturn(new PedidoResumen("WS-1", "PAGADO", new BigDecimal("1"), List.of()));
        assertThatThrownBy(() -> service.crearIntencion(intencion("WS-1")))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void webhookAprobadoConfirmaPedido() {
        Pago p = Pago.builder().id("PAG-1").pedidoId("WS-1").estado("PENDIENTE").transaccionId("TX-1").build();
        when(repository.findByTransaccionId("TX-1")).thenReturn(Optional.of(p));
        when(repository.save(any(Pago.class))).thenAnswer(i -> i.getArgument(0));

        Pago r = service.procesarWebhook(webhook("TX-1", true));

        assertThat(r.getEstado()).isEqualTo("APROBADO");
        verify(pedidoClient).confirmarPago("WS-1");
        verify(pedidoClient, never()).cancelar(anyString());
    }

    @Test
    void webhookRechazadoCompensaPedido() {
        Pago p = Pago.builder().id("PAG-1").pedidoId("WS-1").estado("PENDIENTE").transaccionId("TX-1").build();
        when(repository.findByTransaccionId("TX-1")).thenReturn(Optional.of(p));
        when(repository.save(any(Pago.class))).thenAnswer(i -> i.getArgument(0));

        Pago r = service.procesarWebhook(webhook("TX-1", false));

        assertThat(r.getEstado()).isEqualTo("RECHAZADO");
        verify(pedidoClient).cancelar("WS-1");
        verify(pedidoClient, never()).confirmarPago(anyString());
    }

    @Test
    void webhookEsIdempotente() {
        Pago p = Pago.builder().id("PAG-1").pedidoId("WS-1").estado("APROBADO").transaccionId("TX-1").build();
        when(repository.findByTransaccionId("TX-1")).thenReturn(Optional.of(p));

        Pago r = service.procesarWebhook(webhook("TX-1", true));

        assertThat(r.getEstado()).isEqualTo("APROBADO");
        verify(pedidoClient, never()).confirmarPago(anyString());
    }

    @Test
    void webhookTransaccionNoExiste() {
        when(repository.findByTransaccionId("NO")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.procesarWebhook(webhook("NO", true)))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void listarYObtener() {
        when(repository.findAllByOrderByFechaCreacionDesc()).thenReturn(List.of());
        when(repository.findById("PAG-1")).thenReturn(Optional.empty());
        assertThat(service.listar()).isEmpty();
        assertThatThrownBy(() -> service.obtener("PAG-1"))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }
}
