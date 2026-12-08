package com.modaexpress.cupones.config;
import com.modaexpress.cupones.model.*;
import com.modaexpress.cupones.repository.CuponRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.*;
import java.time.LocalDate;

@Configuration
public class DataInitializer {
    @Bean
    CommandLineRunner initCupones(CuponRepository repo) {
        return args -> {
            if (repo.count() == 0) {
                Cupon c1 = new Cupon();
                c1.setCodigo("MODA10"); c1.setDescripcion("10% de descuento en toda la tienda");
                c1.setTipoDescuento(TipoDescuento.PORCENTAJE); c1.setValor(10); c1.setMontoMinimo(10000);
                c1.setUsosMaximos(200); c1.setFechaExpiracion(LocalDate.now().plusMonths(6)); c1.setActivo(true);
                repo.save(c1);

                Cupon c2 = new Cupon();
                c2.setCodigo("BIENVENIDO5000"); c2.setDescripcion("$5.000 de descuento en compras sobre $25.000");
                c2.setTipoDescuento(TipoDescuento.MONTO_FIJO); c2.setValor(5000); c2.setMontoMinimo(25000);
                c2.setUsosMaximos(100); c2.setFechaExpiracion(LocalDate.now().plusMonths(6)); c2.setActivo(true);
                repo.save(c2);
            }
        };
    }
}