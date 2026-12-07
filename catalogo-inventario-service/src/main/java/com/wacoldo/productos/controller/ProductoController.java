package com.wacoldo.productos.controller;

import com.wacoldo.productos.dto.DescuentoStockRequest;
import com.wacoldo.productos.dto.ProductoRequestDTO;
import com.wacoldo.productos.model.Producto;
import com.wacoldo.productos.service.ProductoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * API de catálogo e inventario (`/api/v1/productos`).
 *
 * <p>El RBAC se aplica en el API Gateway: {@code GET} es público (catálogo) y las
 * escrituras + inventario requieren rol de staff.</p>
 */
@RestController
@RequestMapping("/api/v1/productos")
@RequiredArgsConstructor
public class ProductoController {

    private final ProductoService service;

    /** Catálogo público (opcionalmente filtrado por categoría). */
    @GetMapping
    public ResponseEntity<List<Producto>> listar(@RequestParam(required = false) String categoria) {
        if (categoria != null && !categoria.isBlank()) {
            return ResponseEntity.ok(service.listarPorCategoria(categoria));
        }
        return ResponseEntity.ok(service.listar());
    }

    @GetMapping("/{codigo}")
    public ResponseEntity<Producto> obtener(@PathVariable String codigo) {
        return ResponseEntity.ok(service.obtener(codigo));
    }

    @PostMapping
    public ResponseEntity<Producto> crear(@Valid @RequestBody ProductoRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.crear(dto));
    }

    @PutMapping("/{codigo}")
    public ResponseEntity<Producto> actualizar(@PathVariable String codigo,
                                               @Valid @RequestBody ProductoRequestDTO dto) {
        return ResponseEntity.ok(service.actualizar(codigo, dto));
    }

    @DeleteMapping("/{codigo}")
    public ResponseEntity<Void> eliminar(@PathVariable String codigo) {
        service.eliminar(codigo);
        return ResponseEntity.noContent().build();
    }

    /** Endpoint interno de inventario: descuenta stock al confirmar un pedido. */
    @PostMapping("/inventario/descontar-stock")
    public ResponseEntity<List<Producto>> descontarStock(@Valid @RequestBody DescuentoStockRequest request) {
        return ResponseEntity.ok(service.descontarStock(request.items()));
    }

    /** Transacción compensatoria: repone stock cuando un pago es rechazado (Saga). */
    @PostMapping("/inventario/reponer-stock")
    public ResponseEntity<List<Producto>> reponerStock(@Valid @RequestBody DescuentoStockRequest request) {
        return ResponseEntity.ok(service.reponerStock(request.items()));
    }
}
