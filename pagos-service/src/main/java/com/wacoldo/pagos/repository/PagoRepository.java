package com.wacoldo.pagos.repository;

import com.wacoldo.pagos.model.Pago;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PagoRepository extends JpaRepository<Pago, String> {

    Optional<Pago> findByTransaccionId(String transaccionId);

    List<Pago> findByPedidoIdOrderByFechaCreacionDesc(String pedidoId);

    List<Pago> findAllByOrderByFechaCreacionDesc();
}
