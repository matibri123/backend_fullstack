package com.backend.backend.service;

import com.backend.backend.dto.AuthResponse;
import com.backend.backend.dto.LoginRequest;
import com.backend.backend.dto.RegistroRequest;
import com.backend.backend.model.Rol;
import com.backend.backend.model.Usuario;
import com.backend.backend.repository.UsuarioRepository;
import com.backend.backend.security.CustomUserDetailsService;
import com.backend.backend.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private CustomUserDetailsService userDetailsService;

    @InjectMocks
    private AuthService authService;

    @Test
    void registrarCreaClienteYRetornaTokens() {
        RegistroRequest request = new RegistroRequest("Ana Pérez", "ANA@MODAEXPRESS.CL", "Clave1234!");

        when(usuarioRepository.findByCorreo("ana@modaexpress.cl")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("Clave1234!")).thenReturn("$2a$10$hash");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            u.setId(10L);
            return u;
        });

        UserDetails details = User.withUsername("ana@modaexpress.cl").password("$2a$10$hash").roles("CLIENTE").build();
        when(userDetailsService.loadUserByUsername("ana@modaexpress.cl")).thenReturn(details);
        when(jwtService.generarToken(details)).thenReturn("access-jwt");
        when(jwtService.generarRefreshToken(details)).thenReturn("refresh-jwt");

        AuthResponse response = authService.registrar(request);

        assertEquals("access-jwt", response.token());
        assertEquals("refresh-jwt", response.refreshToken());
        assertEquals("CLIENTE", response.rol());
        assertEquals("ana@modaexpress.cl", response.correo());
    }

    @Test
    void registrarLanzaConflictSiCorreoYaExiste() {
        RegistroRequest request = new RegistroRequest("Ana", "ana@modaexpress.cl", "Clave1234!");
        when(usuarioRepository.findByCorreo("ana@modaexpress.cl")).thenReturn(Optional.of(new Usuario()));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> authService.registrar(request)
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void loginFallaConUnauthorizedSiPasswordEsIncorrecta() {
        Usuario usuario = new Usuario("Ana", "ana@modaexpress.cl", "$2a$10$hash", Rol.CLIENTE);
        when(usuarioRepository.findByCorreo("ana@modaexpress.cl")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("MalaClave1!", "$2a$10$hash")).thenReturn(false);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> authService.login(new LoginRequest("ana@modaexpress.cl", "MalaClave1!"))
        );

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    }
}