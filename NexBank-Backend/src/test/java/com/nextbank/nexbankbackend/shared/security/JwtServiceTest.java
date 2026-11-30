package com.nextbank.nexbankbackend.shared.security;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRET = "test-secret-test-secret-test-secret-123";

    private final JwtService service = new JwtService(SECRET, Duration.ofMinutes(15), Duration.ofDays(7));

    @Test
    void validAccessTokenIsParsed() {
        String token = service.generateAccessToken("42", List.of("USER"));

        var claims = service.parseAccessToken(token);

        assertThat(claims).isPresent();
        assertThat(claims.get().getSubject()).isEqualTo("42");
        assertThat(JwtService.rolesOf(claims.get())).containsExactly("USER");
    }

    @Test
    void refreshTokenIsNotAcceptedAsAccessToken() {
        String refresh = service.generateRefreshToken("42");

        assertThat(service.parseAccessToken(refresh)).isEmpty();
        assertThat(service.parseRefreshToken(refresh)).isPresent();
    }

    @Test
    void expiredTokenIsRejected() {
        var expired = new JwtService(SECRET, Duration.ofMinutes(-1), Duration.ofDays(7));

        assertThat(service.parseAccessToken(expired.generateAccessToken("42", List.of()))).isEmpty();
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        var other = new JwtService("another-secret-another-secret-12345678", Duration.ofMinutes(15), Duration.ofDays(7));

        assertThat(service.parseAccessToken(other.generateAccessToken("42", List.of()))).isEmpty();
    }

    @Test
    void garbageIsRejected() {
        assertThat(service.parseAccessToken("not-a-jwt")).isEmpty();
    }

    @Test
    void shortSecretFailsFast() {
        assertThatThrownBy(() -> new JwtService("short", Duration.ofMinutes(1), Duration.ofDays(1)))
                .isInstanceOf(RuntimeException.class);
    }
}
