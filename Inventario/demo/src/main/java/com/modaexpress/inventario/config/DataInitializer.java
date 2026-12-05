package com.modaexpress.inventario.config;

import com.modaexpress.inventario.dto.InventarioRequest;
import com.modaexpress.inventario.repository.InventarioRepository;
import com.modaexpress.inventario.service.InventarioService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    private final InventarioRepository inventarioRepository;
    private final InventarioService inventarioService;

    public DataInitializer(InventarioRepository inventarioRepository, InventarioService inventarioService) {
        this.inventarioRepository = inventarioRepository;
        this.inventarioService = inventarioService;
    }

    @Override
    public void run(String... args) {
        if (inventarioRepository.count() == 0) {
            inventarioService.registrarVariante(new InventarioRequest("PR001", "S", "UNICO", 15, 5), "SYSTEM");
            inventarioService.registrarVariante(new InventarioRequest("PR001", "M", "UNICO", 20, 5), "SYSTEM");
            inventarioService.registrarVariante(new InventarioRequest("PR001", "L", "UNICO", 10, 5), "SYSTEM");
            inventarioService.registrarVariante(new InventarioRequest("PR002", "M", "UNICO", 15, 5), "SYSTEM");
            inventarioService.registrarVariante(new InventarioRequest("PR002", "L", "UNICO", 15, 5), "SYSTEM");
            inventarioService.registrarVariante(new InventarioRequest("PR003", "S", "UNICO", 10, 4), "SYSTEM");
            inventarioService.registrarVariante(new InventarioRequest("PR003", "M", "UNICO", 10, 4), "SYSTEM");
            inventarioService.registrarVariante(new InventarioRequest("PR004", "M", "UNICO", 4, 5), "SYSTEM"); // En alerta
        }
    }
}