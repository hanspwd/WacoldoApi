package com.wacoldo.productos.config;

import com.wacoldo.productos.model.Producto;
import com.wacoldo.productos.repository.ProductoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Seed del catálogo alineado con {@code WacoldoWeb/src/data/products.ts}.
 * Solo corre fuera del perfil `test` y si la tabla de productos está vacía.
 */
@Component
@Profile("!test")
@RequiredArgsConstructor
@Slf4j
public class SeedDataConfig implements CommandLineRunner {

    private final ProductoRepository repository;

    @Override
    public void run(String... args) {
        if (repository.count() > 0) {
            return;
        }
        String ts = Instant.now().toString();
        repository.saveAll(List.of(
                producto("PRD-001", "Auriculares Inalámbricos Pro",
                        "Auriculares con cancelación activa de ruido, 30 horas de batería y micrófono integrado para llamadas.",
                        "49990", 25, 5, "Tecnología", "/img/ariculares_inalambricos.png", ts),
                producto("PRD-002", "Teclado Mecánico RGB",
                        "Teclado mecánico con switches táctiles, retroiluminación RGB personalizable y reposamuñecas magnético.",
                        "35990", 40, 8, "Tecnología", "/img/teclado_mecanico.png", ts),
                producto("PRD-003", "Polera Algodón Premium",
                        "Polera de algodón 100% peinado, corte regular y variedad de colores disponibles.",
                        "12990", 60, 10, "Ropa", "/img/polera_algodon.png", ts),
                producto("PRD-004", "Zapatillas Urbanas Flex",
                        "Zapatillas ligeras con suela amortiguada, ideales para el uso diario y actividades deportivas livianas.",
                        "42990", 32, 6, "Deportes", "/img/zapatillas_flex.png", ts),
                producto("PRD-005", "Lámpara de Escritorio LED",
                        "Lámpara con 3 niveles de brillo, tinte de luz ajustable y puerto USB para cargar dispositivos.",
                        "19990", 3, 5, "Hogar", "/img/lampara_led.png", ts),
                producto("PRD-006", "Termo Acero Inoxidable 1L",
                        "Termo de acero inoxidable que mantiene la temperatura por 12 horas, con tapa hermética.",
                        "15990", 0, 4, "Hogar", "/img/termo.png", ts),
                producto("PRD-007", "Café de Grano Premium 500g",
                        "Mezcla de granos arábica y robusta con notas a chocolate y caramelo, tueste medio.",
                        "8990", 80, 15, "Alimentos", "/img/cafe.png", ts),
                producto("PRD-008", "Botella Deportiva 750ml",
                        "Botella de acero inoxidable libre de BPA con tapa antiderrame, apta para bebidas frías y calientes.",
                        "0", 50, 10, "Deportes", "/img/botella_deportive.png", ts)
        ));
        log.info("Seed de catálogo creado con {} productos", repository.count());
    }

    private Producto producto(String codigo, String nombre, String descripcion, String precio,
                              int stock, int stockCritico, String categoria, String imagen, String ts) {
        return Producto.builder()
                .codigo(codigo)
                .nombre(nombre)
                .descripcion(descripcion)
                .precio(new BigDecimal(precio))
                .stock(stock)
                .stockCritico(stockCritico)
                .categoria(categoria)
                .imagen(imagen)
                .actualizadoEn(ts)
                .build();
    }
}
