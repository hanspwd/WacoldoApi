package com.wacoldo.contacto.repository;

import com.wacoldo.contacto.model.MensajeContacto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MensajeContactoRepository extends JpaRepository<MensajeContacto, String> {

    List<MensajeContacto> findAllByOrderByFechaDesc();
}
