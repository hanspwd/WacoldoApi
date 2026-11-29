package com.wacoldo.usuarios.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.wacoldo.usuarios.security.DireccionOwnershipInterceptor;

import lombok.RequiredArgsConstructor;

/**
 * Registra el interceptor anti-IDOR de direcciones. Excluido del perfil `test` para no requerir
 * el repositorio en las pruebas de controlador (@WebMvcTest).
 */
@Configuration
@Profile("!test")
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final DireccionOwnershipInterceptor direccionOwnershipInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(direccionOwnershipInterceptor)
                .addPathPatterns("/api/v1/usuarios/direcciones/**");
    }
}