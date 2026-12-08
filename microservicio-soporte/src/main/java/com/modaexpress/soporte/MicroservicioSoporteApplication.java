package com.modaexpress.soporte;

import com.modaexpress.soporte.model.TicketSoporte;
import com.modaexpress.soporte.repository.TicketSoporteRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class MicroservicioSoporteApplication {

    public static void main(String[] args) {
        SpringApplication.run(MicroservicioSoporteApplication.class, args);
    }

    @Bean
    CommandLineRunner seedTickets(TicketSoporteRepository repo) {
        return args -> {
            if (repo.count() == 0) {
                TicketSoporte t1 = new TicketSoporte();
                t1.setCodigo("TCK-1001");
                t1.setUsuarioEmail("cliente@modaexpress.cl");
                t1.setUsuarioNombre("Camila Soto");
                t1.setBoletaId(1L);
                t1.setTipo("CONSULTA");
                t1.setPrioridad("MEDIA");
                t1.setAsunto("Consulta sobre guía de tallas Jeans Slim Fit");
                t1.setDescripcion("Hola, compré talla L y quisiera confirmar si el calce es ajustado en cintura.");
                t1.setEstado("RESUELTO");
                t1.setRespuestaAdmin("Hola Camila, el modelo Slim Fit tiene calce estándar en cintura y ajustado en pierna.");
                repo.save(t1);

                TicketSoporte t2 = new TicketSoporte();
                t2.setCodigo("TCK-1002");
                t2.setUsuarioEmail("sayri@modaexpress.cl");
                t2.setUsuarioNombre("Sayri");
                t2.setBoletaId(2L);
                t2.setTipo("RECLAMO");
                t2.setPrioridad("ALTA");
                t2.setAsunto("Demora en actualización de seguimiento");
                t2.setDescripcion("Mi pedido aparece en preparación desde ayer y necesito confirmar fecha de despacho.");
                t2.setEstado("ABIERTO");
                repo.save(t2);
            }
        };
    }
}
