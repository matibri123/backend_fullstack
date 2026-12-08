package com.modaexpress.cupones.security;
import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Service;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
public class JwtService {
    @Value("${jwt.secret}")
    private String secretKey;

    private SecretKey getSigningKey() {
        try { return Keys.hmacShaKeyFor(Decoders.BASE64.decode(secretKey.trim())); }
        catch (Exception e) { return Keys.hmacShaKeyFor(secretKey.trim().getBytes(StandardCharsets.UTF_8)); }
    }

    public Claims extractAllClaims(String token) {
        return Jwts.parser().verifyWith(getSigningKey()).build().parseSignedClaims(token).getPayload();
    }

    public String extractUsername(String token) { return extractAllClaims(token).getSubject(); }

    public List<SimpleGrantedAuthority> extractAuthorities(String token) {
        Claims claims = extractAllClaims(token);
        List<SimpleGrantedAuthority> authorities = new ArrayList<>();
        Object rawRole = claims.get("role") != null ? claims.get("role") : claims.get("rol");
        if (rawRole != null) authorities.add(toAuthority(rawRole.toString()));
        Object rawRoles = claims.get("roles") != null ? claims.get("roles") : claims.get("authorities");
        if (rawRoles instanceof Collection<?> col) {
            for (Object item : col) authorities.add(toAuthority(item.toString()));
        }
        if (authorities.isEmpty()) authorities.add(new SimpleGrantedAuthority("ROLE_CLIENTE"));
        return authorities;
    }

    private SimpleGrantedAuthority toAuthority(String role) {
        String clean = role.trim().toUpperCase();
        return new SimpleGrantedAuthority(clean.startsWith("ROLE_") ? clean : "ROLE_" + clean);
    }
}