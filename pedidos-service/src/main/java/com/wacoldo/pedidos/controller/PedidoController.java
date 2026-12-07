package com.wacoldo.pedidos.controller;

import com.wacoldo.pedidos.dto.CrearPedidoRequest;
import com.wacoldo.pedidos.model.Pedido;
import com.wacoldo.pedidos.service.PedidoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * API de pedidos (`/api/v1/pedidos`). Todos los endpoints requieren autenticación
 * (RBAC en el gateway). La identidad del cliente llega como {@code X-User-Id}.
 */
@RestController
@RequestMapping("/api/v1/pedidos")
@RequiredArgsConstructor
public class PedidoController {

    private final PedidoService service;

    /** Crea un pedido desde el carrito (contrato del frontend: POST /api/v1/pedidos/cliente). */
    @PostMapping("/cliente")
    public ResponseEntity<Pedido> crearParaCliente(@RequestHeader(value = "X-User-Id", required = false) String userId,
                                                   @Valid @RequestBody CrearPedidoRequest request) {
        Pedido pedido = service.crearPedido(parseUserId(userId), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(pedido);
    }

    @PostMapping
    public ResponseEntity<Pedido> crear(@RequestHeader(value = "X-User-Id", required = false) String userId,
                                        @Valid @RequestBody CrearPedidoRequest request) {
        Pedido pedido = service.crearPedido(parseUserId(userId), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(pedido);
    }

    /** Pedidos del usuario autenticado. */
    @GetMapping("/cliente")
    public ResponseEntity<List<Pedido>> listarDelCliente(@RequestHeader(value = "X-User-Id", required = false) String userId) {
        return ResponseEntity.ok(service.listarPorCliente(parseUserId(userId)));
    }

    /** Listado completo (operativo, para staff). */
    @GetMapping
    public ResponseEntity<List<Pedido>> listar() {
        return ResponseEntity.ok(service.listar());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Pedido> obtener(@PathVariable String id) {
        return ResponseEntity.ok(service.obtener(id));
    }

    /** Confirma el pago (invocado por pagos-service al aprobarse la transacción). */
    @PostMapping("/{id}/confirmar")
    public ResponseEntity<Pedido> confirmarPago(@PathVariable String id) {
        return ResponseEntity.ok(service.confirmarPago(id));
    }

    /** Cancela el pedido y repone stock (compensación de la Saga si el pago se rechaza). */
    @PostMapping("/{id}/cancelar")
    public ResponseEntity<Pedido> cancelar(@PathVariable String id) {
        return ResponseEntity.ok(service.cancelar(id));
    }

    private static Long parseUserId(String userId) {
        if (userId == null || userId.isBlank()) {
            return 0L;
        }
        try {
            return Long.parseLong(userId.trim());
        } catch (NumberFormatException e) {
            return 0L;
        }
    }
}
