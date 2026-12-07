package com.wacoldo.pedidos.service;

import com.wacoldo.pedidos.client.CatalogoClient;
import com.wacoldo.pedidos.client.CatalogoProducto;
import com.wacoldo.pedidos.exception.RecursoNoEncontradoException;
import com.wacoldo.pedidos.dto.CrearPedidoRequest;
import com.wacoldo.pedidos.model.Pedido;
import com.wacoldo.pedidos.model.PedidoItem;
import com.wacoldo.pedidos.repository.PedidoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Lógica de pedidos. El total se calcula SIEMPRE en el servidor a partir del precio
 * autoritativo del catálogo (nunca se confía en el precio del navegador).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PedidoService {

    /** Cupones vigentes, alineados con {@code WacoldoWeb/src/data/coupons.ts}. */
    private static final Map<String, Integer> CUPONES = Map.of(
            "DUOC10", 10,
            "BIENVENIDA15", 15
    );

    private final PedidoRepository repository;
    private final CatalogoClient catalogoClient;

    @Transactional
    public Pedido crearPedido(Long clienteId, CrearPedidoRequest request) {
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new IllegalArgumentException("El pedido debe incluir al menos un ítem.");
        }

        List<PedidoItem> items = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;

        for (CrearPedidoRequest.Item item : request.getItems()) {
            if (item == null || item.getCodigo() == null || item.getCodigo().isBlank() || item.getCantidad() <= 0) {
                throw new IllegalArgumentException("Ítem de pedido inválido (código/cantidad).");
            }
            CatalogoProducto producto = catalogoClient.obtener(item.getCodigo().trim());
            if (producto == null) {
                throw new RecursoNoEncontradoException("Producto no encontrado en catálogo: " + item.getCodigo());
            }
            if (producto.stock() < item.getCantidad()) {
                throw new IllegalStateException("Stock insuficiente para '" + producto.nombre()
                        + "' (disponible: " + producto.stock() + ").");
            }
            items.add(PedidoItem.builder()
                    .codigo(producto.codigo())
                    .nombre(producto.nombre())
                    .precio(producto.precio())
                    .cantidad(item.getCantidad())
                    .imagen(producto.imagen())
                    .build());
            subtotal = subtotal.add(producto.precio().multiply(BigDecimal.valueOf(item.getCantidad())));
        }

        String cuponAplicado = request.getCupon() != null ? request.getCupon().trim().toUpperCase() : "";
        int porcentaje = CUPONES.getOrDefault(cuponAplicado, 0);
        BigDecimal descuento = BigDecimal.valueOf(Math.round(subtotal.doubleValue() * porcentaje / 100.0));
        BigDecimal total = subtotal.subtract(descuento);

        Pedido pedido = Pedido.builder()
                .id(generarId())
                .clienteId(clienteId)
                .clienteCorreo(request.getClienteCorreo())
                .clienteNombre(request.getClienteNombre())
                .items(items)
                .subtotal(subtotal)
                .descuento(descuento)
                .porcentajeDescuento(porcentaje)
                .cupon(porcentaje > 0 ? cuponAplicado : null)
                .total(total)
                .estado("CONFIRMADA")
                .fechaCreacion(Instant.now().toString())
                .build();

        Pedido guardado = repository.save(pedido);
        descontarStockCatalogo(guardado);
        return guardado;
    }

    private void descontarStockCatalogo(Pedido pedido) {
        List<CatalogoClient.DescuentoItem> descuentos = pedido.getItems().stream()
                .map(i -> new CatalogoClient.DescuentoItem(i.getCodigo(), i.getCantidad()))
                .toList();
        try {
            catalogoClient.descontarStock(descuentos);
        } catch (Exception e) {
            // El pedido ya quedó registrado; el descuento de stock puede reconciliarse.
            log.error("Pedido {} registrado pero falló el descuento de stock en catálogo: {}",
                    pedido.getId(), e.getMessage());
        }
    }

    /** Marca el pedido como PAGADO (lo invoca pagos-service al aprobarse la transacción). Idempotente. */
    @Transactional
    public Pedido confirmarPago(String id) {
        Pedido pedido = obtener(id);
        if ("PAGADO".equals(pedido.getEstado())) {
            return pedido;
        }
        pedido.setEstado("PAGADO");
        return repository.save(pedido);
    }

    /**
     * Cancela el pedido y repone el stock (transacción compensatoria de la Saga
     * cuando el pago es rechazado). Idempotente.
     */
    @Transactional
    public Pedido cancelar(String id) {
        Pedido pedido = obtener(id);
        if ("CANCELADA".equals(pedido.getEstado())) {
            return pedido;
        }
        if ("PAGADO".equals(pedido.getEstado())) {
            throw new IllegalStateException("No se puede cancelar un pedido ya pagado.");
        }
        pedido.setEstado("CANCELADA");
        Pedido guardado = repository.save(pedido);
        reponerStockCatalogo(guardado);
        return guardado;
    }

    private void reponerStockCatalogo(Pedido pedido) {
        List<CatalogoClient.DescuentoItem> reposiciones = pedido.getItems().stream()
                .map(i -> new CatalogoClient.DescuentoItem(i.getCodigo(), i.getCantidad()))
                .toList();
        try {
            catalogoClient.reponerStock(reposiciones);
        } catch (Exception e) {
            log.error("Pedido {} cancelado pero falló la reposición de stock en catálogo: {}",
                    pedido.getId(), e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public List<Pedido> listar() {
        return repository.findAllByOrderByFechaCreacionDesc();
    }

    @Transactional(readOnly = true)
    public List<Pedido> listarPorCliente(Long clienteId) {
        return repository.findByClienteIdOrderByFechaCreacionDesc(clienteId);
    }

    @Transactional(readOnly = true)
    public Pedido obtener(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Pedido no encontrado: " + id));
    }

    private static String generarId() {
        String tail = String.valueOf(System.currentTimeMillis());
        return "WS-" + tail.substring(Math.max(0, tail.length() - 6));
    }
}
