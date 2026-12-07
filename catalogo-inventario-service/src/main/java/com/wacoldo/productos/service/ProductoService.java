package com.wacoldo.productos.service;

import com.wacoldo.productos.dto.DescuentoStockRequest;
import com.wacoldo.productos.dto.ProductoRequestDTO;
import com.wacoldo.productos.exception.RecursoNoEncontradoException;
import com.wacoldo.productos.model.Producto;
import com.wacoldo.productos.repository.ProductoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Lógica de negocio del catálogo e inventario. El descuento de stock es la operación
 * que consumirá el servicio de pedidos al confirmar una compra.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ProductoService {

    private final ProductoRepository repository;

    @Transactional(readOnly = true)
    public List<Producto> listar() {
        return repository.findAllByOrderByCodigoAsc();
    }

    @Transactional(readOnly = true)
    public List<Producto> listarPorCategoria(String categoria) {
        return repository.findByCategoriaIgnoreCaseOrderByCodigoAsc(categoria.trim());
    }

    @Transactional(readOnly = true)
    public Producto obtener(String codigo) {
        return repository.findByCodigoIgnoreCase(codigo.trim())
                .orElseThrow(() -> new RecursoNoEncontradoException("Producto no encontrado en catálogo: " + codigo));
    }

    @Transactional
    public Producto crear(ProductoRequestDTO dto) {
        String codigo = dto.getCodigo() != null ? dto.getCodigo().trim() : "";
        if (codigo.isEmpty()) {
            throw new IllegalArgumentException("El código del producto es obligatorio.");
        }
        if (repository.findByCodigoIgnoreCase(codigo).isPresent()) {
            throw new IllegalArgumentException("Ya existe un producto con el código: " + codigo);
        }
        Producto producto = Producto.builder()
                .codigo(codigo)
                .nombre(dto.getNombre().trim())
                .descripcion(texto(dto.getDescripcion()))
                .precio(dto.getPrecio() != null ? dto.getPrecio() : BigDecimal.ZERO)
                .stock(Math.max(0, valor(dto.getStock())))
                .stockCritico(Math.max(0, valor(dto.getStockCritico())))
                .categoria(dto.getCategoria().trim())
                .imagen(texto(dto.getImagen()))
                .actualizadoEn(Instant.now().toString())
                .build();
        return repository.save(producto);
    }

    @Transactional
    public Producto actualizar(String codigo, ProductoRequestDTO dto) {
        Producto existente = obtener(codigo);
        existente.setNombre(dto.getNombre().trim());
        existente.setDescripcion(texto(dto.getDescripcion()));
        if (dto.getPrecio() != null) {
            existente.setPrecio(dto.getPrecio());
        }
        if (dto.getStock() != null) {
            existente.setStock(Math.max(0, dto.getStock()));
        }
        if (dto.getStockCritico() != null) {
            existente.setStockCritico(Math.max(0, dto.getStockCritico()));
        }
        existente.setCategoria(dto.getCategoria().trim());
        existente.setImagen(texto(dto.getImagen()));
        existente.setActualizadoEn(Instant.now().toString());
        return repository.save(existente);
    }

    @Transactional
    public void eliminar(String codigo) {
        Producto existente = obtener(codigo);
        repository.delete(existente);
    }

    /**
     * Descuenta stock de forma atómica (acotado a 0) para los ítems indicados.
     * Devuelve el catálogo completo actualizado.
     */
    @Transactional
    public List<Producto> descontarStock(List<DescuentoStockRequest.Item> items) {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("La lista de ítems para descontar stock no puede estar vacía.");
        }
        for (DescuentoStockRequest.Item item : items) {
            if (item == null || item.codigo() == null || item.codigo().isBlank()) {
                continue;
            }
            repository.findByCodigoIgnoreCase(item.codigo().trim()).ifPresent(producto -> {
                int comprado = Math.max(0, item.cantidad());
                producto.setStock(Math.max(0, producto.getStock() - comprado));
                producto.setActualizadoEn(Instant.now().toString());
                repository.save(producto);
            });
        }
        return repository.findAllByOrderByCodigoAsc();
    }

    /**
     * Repone stock (operación inversa a {@link #descontarStock}). Se usa como
     * transacción compensatoria de la Saga cuando un pago es rechazado.
     */
    @Transactional
    public List<Producto> reponerStock(List<DescuentoStockRequest.Item> items) {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("La lista de ítems para reponer stock no puede estar vacía.");
        }
        for (DescuentoStockRequest.Item item : items) {
            if (item == null || item.codigo() == null || item.codigo().isBlank()) {
                continue;
            }
            repository.findByCodigoIgnoreCase(item.codigo().trim()).ifPresent(producto -> {
                int cantidad = Math.max(0, item.cantidad());
                producto.setStock(producto.getStock() + cantidad);
                producto.setActualizadoEn(Instant.now().toString());
                repository.save(producto);
            });
        }
        return repository.findAllByOrderByCodigoAsc();
    }

    private static String texto(String valor) {
        return valor == null ? "" : valor.trim();
    }

    private static int valor(Integer valor) {
        return valor == null ? 0 : valor;
    }
}
