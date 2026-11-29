package com.backend.backend.config;

import com.backend.backend.model.Categoria;
import com.backend.backend.model.Producto;
import com.backend.backend.model.Rol;
import com.backend.backend.model.Usuario;
import com.backend.backend.repository.CategoriaRepository;
import com.backend.backend.repository.ProductoRepository;
import com.backend.backend.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.admin-password:Admin1234!}")
    private String adminPassword;

    @Value("${app.seed.vendedor-password:Vendedor1234!}")
    private String vendedorPassword;

    @Value("${app.seed.cliente-password:Cliente1234!}")
    private String clientePassword;

    public DataInitializer(
            UsuarioRepository usuarioRepository,
            CategoriaRepository categoriaRepository,
            ProductoRepository productoRepository,
            PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.categoriaRepository = categoriaRepository;
        this.productoRepository = productoRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        cargarUsuariosIniciales();
        cargarCatalogoInicial();
    }

    private void cargarUsuariosIniciales() {
        if (usuarioRepository.count() > 0) {
            return;
        }

        Usuario admin = new Usuario(
                "Administrador ModaExpress",
                "admin@modaexpress.cl",
                passwordEncoder.encode(adminPassword),
                Rol.ADMIN
        );

        Usuario vendedor = new Usuario(
                "Vendedor Tienda",
                "vendedor@modaexpress.cl",
                passwordEncoder.encode(vendedorPassword),
                Rol.VENDEDOR
        );

        Usuario cliente = new Usuario(
                "Cliente Demo",
                "cliente@modaexpress.cl",
                passwordEncoder.encode(clientePassword),
                Rol.CLIENTE
        );

        usuarioRepository.saveAll(List.of(admin, vendedor, cliente));
    }

    private void cargarCatalogoInicial() {
        if (categoriaRepository.count() > 0 || productoRepository.count() > 0) {
            return;
        }

        Categoria hombre = categoriaRepository.save(new Categoria("HOMBRE"));
        Categoria mujer = categoriaRepository.save(new Categoria("MUJER"));

        List<Producto> productos = List.of(
                new Producto(
                        "PR001",
                        "Polera básica de algodón",
                        hombre,
                        "/img/Polera.jpg",
                        12000,
                        45,
                        "Polera confeccionada en 100% algodón suave y transpirable. Corte regular clásico, ideal para combinar con cualquier prenda y para uso diario."
                ),
                new Producto(
                        "PR002",
                        "Jeans Slim Fit",
                        hombre,
                        "/img/Jeans.png",
                        25000,
                        30,
                        "Jeans de corte Slim Fit con mezclilla elástica de alta durabilidad. Perfectos para un estilo casual y moderno."
                ),
                new Producto(
                        "PR003",
                        "Vestido floral",
                        mujer,
                        "/img/Vestido.png",
                        35000,
                        20,
                        "Vestido corto con estampado floral, tela ligera y corte fresco ideal para temporadas cálidas."
                ),
                new Producto(
                        "PR004",
                        "Blusa de seda",
                        mujer,
                        "/img/Blusa.png",
                        28000,
                        15,
                        "Blusa elegante de acabado satinado tipo seda. Suave al tacto y perfecta para ocasiones formales o de oficina."
                )
        );

        productoRepository.saveAll(productos);
    }
}