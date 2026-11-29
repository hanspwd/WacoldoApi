package com.wacoldo.auth.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Lista de revocación de JWT por {@code jti}. NO almacena el token en sí (solo su identificador
 * único y su expiración), cumpliendo con "el JWT no se guarda": permite invalidar un token
 * (p. ej. tras un logout) antes de su expiración natural.
 */
@Entity
@Table(name = "token_revocado")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class TokenRevocado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String jti;

    @Column(nullable = false)
    private LocalDateTime expiraEn;

    @Column(nullable = false)
    private LocalDateTime creadoEn;
}