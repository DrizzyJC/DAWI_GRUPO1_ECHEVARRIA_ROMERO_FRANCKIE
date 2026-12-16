package com.mercagestion.security;

import com.mercagestion.entity.Usuario;
import com.mercagestion.enums.NombreRol;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Optional;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class JwtServiceImpl implements JwtService {

    private static final String CLAIM_ROL = "rol";

    private final SecretKey clave;
    private final long minutosExpiracion;
    private final Clock clock;

    public JwtServiceImpl(@Value("${app.jwt.secret}") String secreto,
                          @Value("${app.jwt.expiration-minutes}") long minutosExpiracion,
                          Clock clock) {
        byte[] bytes = secreto.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET debe tener al menos 32 caracteres.");
        }
        this.clave = Keys.hmacShaKeyFor(bytes);
        this.minutosExpiracion = minutosExpiracion;
        this.clock = clock;
    }

    @Override
    public String generarToken(Usuario usuario) {
        Instant ahora = clock.instant();
        return Jwts.builder()
                .subject(usuario.getUsername())
                .claim(CLAIM_ROL, usuario.getRol().getNombre().name())
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(minutosExpiracion, ChronoUnit.MINUTES)))
                .signWith(clave)
                .compact();
    }

    @Override
    public Optional<DatosToken> leerToken(String token) {
        try {
            Claims claims = Jwts.parser().verifyWith(clave).build().parseSignedClaims(token).getPayload();
            NombreRol rol = NombreRol.valueOf(claims.get(CLAIM_ROL, String.class));
            return Optional.of(new DatosToken(claims.getSubject(), rol));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
