package com.wacoldo.pagos.client;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.List;

/**
 * Cliente interno hacia {@code pedidos-service}. Permite confirmar el pago
 * (Saga: pedido -> PAGADO) o cancelar el pedido (compensación, repone stock).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class PedidoClient {

    private final RestTemplate restTemplate;

    @Value("${app.services.pedidos-url:http://localhost:8089}")
    private String pedidosUrl;

    public record PedidoResumen(String id, String estado, BigDecimal total, List<Item> items) {

        public record Item(String codigo, int cantidad) {
        }
    }

    /** Devuelve el pedido o {@code null} si no existe. */
    public PedidoResumen obtener(String pedidoId) {
        String url = pedidosUrl + "/api/v1/pedidos/" + pedidoId;
        try {
            return restTemplate.getForObject(url, PedidoResumen.class);
        } catch (HttpClientErrorException.NotFound e) {
            return null;
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo consultar el pedido: " + e.getMessage());
        }
    }

    public void confirmarPago(String pedidoId) {
        restTemplate.postForEntity(pedidosUrl + "/api/v1/pedidos/" + pedidoId + "/confirmar", null, Void.class);
    }

    public void cancelar(String pedidoId) {
        restTemplate.postForEntity(pedidosUrl + "/api/v1/pedidos/" + pedidoId + "/cancelar", null, Void.class);
    }
}
