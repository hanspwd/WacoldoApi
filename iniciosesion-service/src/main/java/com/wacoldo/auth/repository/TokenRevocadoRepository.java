package com.wacoldo.auth.repository;

import java.time.LocalDateTime;

import org.springframework.data.jpa.repository.JpaRepository;

import com.wacoldo.auth.model.TokenRevocado;

public interface TokenRevocadoRepository extends JpaRepository<TokenRevocado, Long> {

    boolean existsByJti(String jti);

    void deleteByExpiraEnBefore(LocalDateTime limite);
}