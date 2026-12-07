package com.wacoldo.pedidos.config;

import com.wacoldo.pedidos.security.InternalOnlyInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Registra el interceptor de endpoints internos (confirmar/cancelar pedido).
 * Excluido del perfil `test`.
 */
@Configuration
@Profile("!test")
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final InternalOnlyInterceptor internalOnlyInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(internalOnlyInterceptor)
                .addPathPatterns("/api/v1/pedidos/*/confirmar", "/api/v1/pedidos/*/cancelar");
    }
}