package com.wacoldo.productos.repository;

import com.wacoldo.productos.model.Producto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProductoRepository extends JpaRepository<Producto, String> {

    Optional<Producto> findByCodigoIgnoreCase(String codigo);

    List<Producto> findAllByOrderByCodigoAsc();

    List<Producto> findByCategoriaIgnoreCaseOrderByCodigoAsc(String categoria);
}
