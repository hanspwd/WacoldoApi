package com.wacoldo.pagos.controller;

import com.wacoldo.pagos.dto.CrearIntencionPagoRequest;
import com.wacoldo.pagos.dto.WebhookPagoRequest;
import com.wacoldo.pagos.model.Pago;
import com.wacoldo.pagos.service.PagoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * API de pagos (`/api/v1/pagos`). Requiere autenticación (RBAC en el gateway).
 * El monto nunca llega del cliente: se toma del pedido autoritativo.
 */
@RestController
@RequestMapping("/api/v1/pagos")
@RequiredArgsConstructor
public class PagoController {

    private final PagoService service;

    /** Crea la intención de pago para un pedido. */
    @PostMapping("/intencion")
    public ResponseEntity<Pago> crearIntencion(@Valid @RequestBody CrearIntencionPagoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.crearIntencion(request));
    }

    /** Notificación del PSP con el resultado (aprobado/rechazado). Dispara la Saga. */
    @PostMapping("/webhook")
    public ResponseEntity<Pago> webhook(@Valid @RequestBody WebhookPagoRequest request) {
        return ResponseEntity.ok(service.procesarWebhook(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Pago> obtener(@PathVariable String id) {
        return ResponseEntity.ok(service.obtener(id));
    }

    @GetMapping("/pedido/{pedidoId}")
    public ResponseEntity<List<Pago>> listarPorPedido(@PathVariable String pedidoId) {
        return ResponseEntity.ok(service.listarPorPedido(pedidoId));
    }

    @GetMapping
    public ResponseEntity<List<Pago>> listar() {
        return ResponseEntity.ok(service.listar());
    }
}
