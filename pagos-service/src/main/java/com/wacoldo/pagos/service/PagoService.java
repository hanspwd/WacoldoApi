package com.wacoldo.pagos.service;

import com.wacoldo.pagos.client.PedidoClient;
import com.wacoldo.pagos.client.PedidoClient.PedidoResumen;
import com.wacoldo.pagos.dto.CrearIntencionPagoRequest;
import com.wacoldo.pagos.dto.WebhookPagoRequest;
import com.wacoldo.pagos.exception.RecursoNoEncontradoException;
import com.wacoldo.pagos.model.Pago;
import com.wacoldo.pagos.repository.PagoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Orquesta el pago mediante la Saga del checkout:
 * <ul>
 *   <li>Aprobado  → pedido pasa a PAGADO.</li>
 *   <li>Rechazado → compensación: pedido se cancela y se repone el stock.</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PagoService {

    private final PagoRepository repository;
    private final PedidoClient pedidoClient;
    private final ProveedorPago proveedorPago;

    @Transactional
    public Pago crearIntencion(CrearIntencionPagoRequest request) {
        PedidoResumen pedido = pedidoClient.obtener(request.getPedidoId().trim());
        if (pedido == null) {
            throw new RecursoNoEncontradoException("Pedido no encontrado: " + request.getPedidoId());
        }
        if ("PAGADO".equals(pedido.estado())) {
            throw new IllegalStateException("El pedido ya está pagado.");
        }
        if ("CANCELADA".equals(pedido.estado())) {
            throw new IllegalStateException("El pedido está cancelado.");
        }

        BigDecimal monto = pedido.total() != null ? pedido.total() : BigDecimal.ZERO;
        String id = generarId();
        ProveedorPago.Intencion intencion = proveedorPago.resultado(id, monto, "CLP");
        String ahora = Instant.now().toString();

        Pago pago = Pago.builder()
                .id(id)
                .pedidoId(pedido.id())
                .monto(monto)
                .moneda("CLP")
                .estado("PENDIENTE")
                .proveedor(proveedorPago.nombre())
                .transaccionId(intencion.transaccionId())
                .urlPago(intencion.urlPago())
                .metodoPago(request.getMetodoPago())
                .fechaCreacion(ahora)
                .fechaActualizacion(ahora)
                .build();
        return repository.save(pago);
    }

    @Transactional
    public Pago procesarWebhook(WebhookPagoRequest request) {
        Pago pago = repository.findByTransaccionId(request.getTransaccionId().trim())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Transacción no encontrada: " + request.getTransaccionId()));

        // Idempotencia: una transacción ya resuelta no se reprocesa.
        if ("APROBADO".equals(pago.getEstado()) || "RECHAZADO".equals(pago.getEstado())) {
            return pago;
        }

        pago.setFechaActualizacion(Instant.now().toString());
        pago.setMensaje(request.getMensaje() != null ? request.getMensaje() : request.getReferencia());

        if (Boolean.TRUE.equals(request.getAprobado())) {
            pago.setEstado("APROBADO");
            Pago guardado = repository.save(pago);
            pedidoClient.confirmarPago(guardado.getPedidoId());
            return guardado;
        }

        pago.setEstado("RECHAZADO");
        Pago guardado = repository.save(pago);
        compensarPedido(guardado.getPedidoId());
        return guardado;
    }

    /** Transacción compensatoria de la Saga: cancelar pedido + reponer stock. */
    private void compensarPedido(String pedidoId) {
        try {
            pedidoClient.cancelar(pedidoId);
        } catch (Exception e) {
            log.error("Fallo la compensación (cancelación) del pedido {}: {}", pedidoId, e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public Pago obtener(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Pago no encontrado: " + id));
    }

    @Transactional(readOnly = true)
    public List<Pago> listarPorPedido(String pedidoId) {
        return repository.findByPedidoIdOrderByFechaCreacionDesc(pedidoId);
    }

    @Transactional(readOnly = true)
    public List<Pago> listar() {
        return repository.findAllByOrderByFechaCreacionDesc();
    }

    private static String generarId() {
        String tail = String.valueOf(System.currentTimeMillis());
        return "PAG-" + tail.substring(Math.max(0, tail.length() - 6));
    }
}
