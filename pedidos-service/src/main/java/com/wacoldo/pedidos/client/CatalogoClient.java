package com.wacoldo.pedidos.client;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.util.List;

/**
 * Cliente interno hacia {@code catalogo-inventario-service}.
 *
 * <p>Es la fuente autoritativa de precio y stock: el pedido NUNCA confía en los
 * valores que envía el navegador. Las llamadas se firman con HMAC (RestTemplate).</p>
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class CatalogoClient {

    private final RestTemplate restTemplate;

    @Value("${app.services.catalogo-url:http://localhost:8087}")
    private String catalogoUrl;

    public record DescuentoItem(String codigo, int cantidad) {
    }

    public record DescuentoPayload(List<DescuentoItem> items) {
    }

    /** Devuelve el producto o {@code null} si no existe en el catálogo. */
    public CatalogoProducto obtener(String codigo) {
        String url = catalogoUrl + "/api/v1/productos/" + codigo;
        try {
            return restTemplate.getForObject(url, CatalogoProducto.class);
        } catch (HttpClientErrorException.NotFound e) {
            return null;
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo consultar el catálogo de productos: " + e.getMessage());
        }
    }

    /** Descuenta stock en el catálogo tras confirmar la compra. */
    public void descontarStock(List<DescuentoItem> items) {
        String url = catalogoUrl + "/api/v1/productos/inventario/descontar-stock";
        restTemplate.postForEntity(url, new DescuentoPayload(items), Void.class);
    }

    /** Repone stock en el catálogo (compensación de la Saga si el pago se rechaza). */
    public void reponerStock(List<DescuentoItem> items) {
        String url = catalogoUrl + "/api/v1/productos/inventario/reponer-stock";
        restTemplate.postForEntity(url, new DescuentoPayload(items), Void.class);
    }
}
