package com.backend.backend.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;

@Service
public class JwtService {

    public static final String TIPO_ACCESS = "access";
    public static final String TIPO_REFRESH = "refresh";

    @Value("${jwt.secret}")
    private String secretKey;

    @Value("${jwt.expiration}")
    private long expiration;

    @Value("${jwt.refresh-expiration}")
    private long refreshExpiration;

    private SecretKey getSigningKey() {
        byte[] keyBytes = Decoders.BASE64.decode(secretKey);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    public String generarToken(UserDetails userDetails) {
        String rol = userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .findFirst()
                .orElse("ROLE_CLIENTE");

        return Jwts.builder()
                .subject(userDetails.getUsername())
                .claim("tipo", TIPO_ACCESS)
                .claim("rol", rol)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(getSigningKey())
                .compact();
    }

    public String generarRefreshToken(UserDetails userDetails) {
        return Jwts.builder()
                .subject(userDetails.getUsername())
                .claim("tipo", TIPO_REFRESH)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + refreshExpiration))
                .signWith(getSigningKey())
                .compact();
    }

    private Claims extraerClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String extraerCorreo(String token) {
        return extraerClaims(token).getSubject();
    }

    public String extraerTipo(String token) {
        return extraerClaims(token).get("tipo", String.class);
    }

    public Date extraerExpiracion(String token) {
        return extraerClaims(token).getExpiration();
    }

    public boolean tokenExpirado(String token) {
        return extraerExpiracion(token).before(new Date());
    }

    public boolean validarAccessToken(String token, UserDetails userDetails) {
        return validarPorTipo(token, userDetails, TIPO_ACCESS);
    }

    public boolean validarRefreshToken(String token, UserDetails userDetails) {
        return validarPorTipo(token, userDetails, TIPO_REFRESH);
    }

    private boolean validarPorTipo(String token, UserDetails userDetails, String tipoEsperado) {
        try {
            Claims claims = extraerClaims(token);
            String correo = claims.getSubject();
            String tipo = claims.get("tipo", String.class);
            Date expiracion = claims.getExpiration();

            return correo != null
                    && correo.equals(userDetails.getUsername())
                    && tipoEsperado.equals(tipo)
                    && expiracion != null
                    && !expiracion.before(new Date())
                    && userDetails.isEnabled();
        } catch (Exception e) {
            return false;
        }
    }
}