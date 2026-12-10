package com.nextbank.nexbankbackend.shared.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Optional;

/**
 * Crea e convalida i JWT. I token di accesso hanno breve durata e autenticano le chiamate API;
 * i token di rinnovo durano più a lungo e possono essere usati solo per ottenere un nuovo token di accesso.
 */
@Service
public class JwtService {

    static final String CLAIM_TYPE = "type";
    static final String CLAIM_ROLES = "roles";
    static final String TYPE_ACCESS = "access";
    static final String TYPE_REFRESH = "refresh";

    private final SecretKey key;
    private final Duration accessTtl;
    private final Duration refreshTtl;

    public JwtService(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.access-ttl:PT15M}") Duration accessTtl,
            @Value("${jwt.refresh-ttl:P7D}") Duration refreshTtl) {
        // hmacShaKeyFor rifiuta segreti più corti di 32 byte, così l'applicazione si arresta subito se il segreto è debole.
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessTtl = accessTtl;
        this.refreshTtl = refreshTtl;
    }

    public String generateAccessToken(String userId, List<String> roles) {
        return build(userId, roles, TYPE_ACCESS, accessTtl);
    }

    public String generateRefreshToken(String userId) {
        return build(userId, List.of(), TYPE_REFRESH, refreshTtl);
    }

    /** Restituisce le informazioni (claims) di un token di accesso valido e non scaduto; altrimenti restituisce un valore vuoto. */
    public Optional<Claims> parseAccessToken(String token) {
        return parse(token, TYPE_ACCESS);
    }

    /** Restituisce le informazioni (claims) di un token di rinnovo valido e non scaduto; altrimenti restituisce un valore vuoto. */
    public Optional<Claims> parseRefreshToken(String token) {
        return parse(token, TYPE_REFRESH);
    }

    @SuppressWarnings("unchecked")
    public static List<String> rolesOf(Claims claims) {
        Object roles = claims.get(CLAIM_ROLES);
        return roles instanceof List<?> list ? (List<String>) list : List.of();
    }

    private String build(String userId, List<String> roles, String type, Duration ttl) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(userId)
                .claim(CLAIM_TYPE, type)
                .claim(CLAIM_ROLES, roles)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(ttl)))
                .signWith(key)
                .compact();
    }

    private Optional<Claims> parse(String token, String expectedType) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            if (claims.getSubject() == null || !expectedType.equals(claims.get(CLAIM_TYPE, String.class))) {
                return Optional.empty();
            }
            return Optional.of(claims);
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
