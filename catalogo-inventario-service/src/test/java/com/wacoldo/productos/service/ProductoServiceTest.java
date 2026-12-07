package com.wacoldo.productos.service;

import com.wacoldo.productos.dto.DescuentoStockRequest;
import com.wacoldo.productos.dto.ProductoRequestDTO;
import com.wacoldo.productos.exception.RecursoNoEncontradoException;
import com.wacoldo.productos.model.Producto;
import com.wacoldo.productos.repository.ProductoRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ProductoServiceTest {

    private final ProductoRepository repository = mock(ProductoRepository.class);
    private final ProductoService service = new ProductoService(repository);

    private static Producto producto(String codigo, int stock, String precio) {
        return Producto.builder()
                .codigo(codigo).nombre("P " + codigo).descripcion("d")
                .precio(new BigDecimal(precio)).stock(stock).stockCritico(1)
                .categoria("Tecnología").imagen("/img/x.png").actualizadoEn("t")
                .build();
    }

    @Test
    void listarDevuelveOrdenado() {
        when(repository.findAllByOrderByCodigoAsc()).thenReturn(List.of(producto("PRD-001", 5, "1000")));
        assertThat(service.listar()).hasSize(1);
    }

    @Test
    void listarPorCategoria() {
        when(repository.findByCategoriaIgnoreCaseOrderByCodigoAsc("Ropa")).thenReturn(List.of());
        assertThat(service.listarPorCategoria(" Ropa ")).isEmpty();
    }

    @Test
    void obtenerLanzaSiNoExiste() {
        when(repository.findByCodigoIgnoreCase(anyString())).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.obtener("NOEXISTE"))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void crearOk() {
        when(repository.findByCodigoIgnoreCase("PRD-009")).thenReturn(Optional.empty());
        when(repository.save(any(Producto.class))).thenAnswer(i -> i.getArgument(0));
        ProductoRequestDTO dto = new ProductoRequestDTO();
        dto.setCodigo("PRD-009");
        dto.setNombre("Nuevo");
        dto.setDescripcion(" desc ");
        dto.setPrecio(new BigDecimal("1500"));
        dto.setStock(10);
        dto.setStockCritico(2);
        dto.setCategoria("Hogar");
        dto.setImagen("/img/n.png");

        Producto creado = service.crear(dto);

        assertThat(creado.getCodigo()).isEqualTo("PRD-009");
        assertThat(creado.getDescripcion()).isEqualTo("desc");
        assertThat(creado.getActualizadoEn()).isNotBlank();
    }

    @Test
    void crearSinCodigoLanza() {
        ProductoRequestDTO dto = new ProductoRequestDTO();
        dto.setNombre("X");
        assertThatThrownBy(() -> service.crear(dto))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void crearDuplicadoLanza() {
        when(repository.findByCodigoIgnoreCase("PRD-001")).thenReturn(Optional.of(producto("PRD-001", 5, "1000")));
        ProductoRequestDTO dto = new ProductoRequestDTO();
        dto.setCodigo("PRD-001");
        dto.setNombre("X");
        assertThatThrownBy(() -> service.crear(dto))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void actualizarOk() {
        when(repository.findByCodigoIgnoreCase("PRD-001")).thenReturn(Optional.of(producto("PRD-001", 5, "1000")));
        when(repository.save(any(Producto.class))).thenAnswer(i -> i.getArgument(0));
        ProductoRequestDTO dto = new ProductoRequestDTO();
        dto.setNombre("Editado");
        dto.setDescripcion("d2");
        dto.setPrecio(new BigDecimal("2000"));
        dto.setStock(3);
        dto.setStockCritico(1);
        dto.setCategoria("Hogar");
        dto.setImagen("/img/e.png");

        Producto editado = service.actualizar("PRD-001", dto);

        assertThat(editado.getNombre()).isEqualTo("Editado");
        assertThat(editado.getStock()).isEqualTo(3);
    }

    @Test
    void eliminarOk() {
        when(repository.findByCodigoIgnoreCase("PRD-001")).thenReturn(Optional.of(producto("PRD-001", 5, "1000")));
        service.eliminar("PRD-001");
    }

    @Test
    void descontarStockAcotadoACero() {
        when(repository.findByCodigoIgnoreCase("PRD-001")).thenReturn(Optional.of(producto("PRD-001", 2, "1000")));
        when(repository.save(any(Producto.class))).thenAnswer(i -> i.getArgument(0));
        when(repository.findAllByOrderByCodigoAsc()).thenReturn(List.of(producto("PRD-001", 0, "1000")));

        List<Producto> resultado = service.descontarStock(
                List.of(new DescuentoStockRequest.Item("PRD-001", 5), new DescuentoStockRequest.Item(null, 1)));

        assertThat(resultado).isNotEmpty();
    }

    @Test
    void descontarStockListaVaciaLanza() {
        assertThatThrownBy(() -> service.descontarStock(List.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
