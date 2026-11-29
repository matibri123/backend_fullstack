package com.backend.backend.dto;

public record AuthResponse(

    String token,
    String refreshToken,
    Long id,
    String nombre,
    String correo,
    String rol

) {}