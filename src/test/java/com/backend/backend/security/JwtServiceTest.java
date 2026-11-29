package com.backend.backend.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;
    private UserDetails userDetails;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secretKey", "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=");
        ReflectionTestUtils.setField(jwtService, "expiration", 1800000L);
        ReflectionTestUtils.setField(jwtService, "refreshExpiration", 604800000L);

        userDetails = User.builder()
                .username("cliente@modaexpress.cl")
                .password("hashedPassword")
                .roles("CLIENTE")
                .build();
    }

    @Test
    void generarYValidarAccessTokenCorrectamente() {
        String accessToken = jwtService.generarToken(userDetails);

        assertNotNull(accessToken);
        assertEquals("cliente@modaexpress.cl", jwtService.extraerCorreo(accessToken));
        assertEquals(JwtService.TIPO_ACCESS, jwtService.extraerTipo(accessToken));
        assertTrue(jwtService.validarAccessToken(accessToken, userDetails));
        assertFalse(jwtService.validarRefreshToken(accessToken, userDetails));
    }

    @Test
    void generarYValidarRefreshTokenCorrectamente() {
        String refreshToken = jwtService.generarRefreshToken(userDetails);

        assertNotNull(refreshToken);
        assertEquals(JwtService.TIPO_REFRESH, jwtService.extraerTipo(refreshToken));
        assertTrue(jwtService.validarRefreshToken(refreshToken, userDetails));
        assertFalse(jwtService.validarAccessToken(refreshToken, userDetails));
    }

    @Test
    void rechazarTokenExpirado() {
        ReflectionTestUtils.setField(jwtService, "expiration", -1000L);
        String tokenExpirado = jwtService.generarToken(userDetails);

        assertFalse(jwtService.validarAccessToken(tokenExpirado, userDetails));
    }
}