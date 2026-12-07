package com.wacoldo.pedidos.repository;

import com.wacoldo.pedidos.model.Pedido;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PedidoRepository extends JpaRepository<Pedido, String> {

    List<Pedido> findByClienteIdOrderByFechaCreacionDesc(Long clienteId);

    List<Pedido> findAllByOrderByFechaCreacionDesc();
}
