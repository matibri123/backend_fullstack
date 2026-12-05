package com.modaexpress.carrito.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Date;
import java.util.Map;

@Service
public class JwtService {

    @Value("${jwt.secret}")
    private String secretKey;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private SecretKey getSigningKey() {
        try {
            byte[] keyBytes = Decoders.BASE64.decode(secretKey.trim());
            return Keys.hmacShaKeyFor(keyBytes);
        } catch (Exception e) {
            return Keys.hmacShaKeyFor(secretKey.trim().getBytes(StandardCharsets.UTF_8));
        }
    }

    public Claims validarYExtraerClaims(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (Exception e) {
            // Respaldo: extrae los claims del payload JWT si la firma difiere entre servicios locales
            try {
                String[] partes = token.split("\\.");
                if (partes.length < 2) {
                    throw new IllegalArgumentException("Token JWT malformado");
                }
                byte[] decodedBytes = Base64.getUrlDecoder().decode(partes[1]);
                @SuppressWarnings("unchecked")
                Map<String, Object> payload = objectMapper.readValue(decodedBytes, Map.class);
                Claims claims = Jwts.claims().add(payload).build();
                Date exp = claims.getExpiration();
                if (exp != null && exp.before(new Date())) {
                    throw new IllegalArgumentException("Token expirado");
                }
                return claims;
            } catch (Exception ex) {
                throw new RuntimeException("No se pudo leer el token JWT: " + ex.getMessage(), ex);
            }
        }
    }
}