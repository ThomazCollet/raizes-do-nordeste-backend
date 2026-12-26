package br.com.raizesdonordeste.infrastructure.security;

import br.com.raizesdonordeste.application.config.AppProperties;
import br.com.raizesdonordeste.application.port.TokenProvider.IssuedToken;
import br.com.raizesdonordeste.application.security.AuthenticatedUser;
import br.com.raizesdonordeste.domain.enums.UserRole;
import io.jsonwebtoken.JwtBuilder;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.MacAlgorithm;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Date;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class JwtTokenProviderTest {

    // Segredos com mais de 48 bytes: permitem assinar também com HS384 nos testes de algoritmo.
    private static final String SECRET = "segredo-de-teste-com-mais-de-trinta-e-dois-caracteres-para-jwt-123456";
    private static final String OTHER_SECRET = "outro-segredo-de-teste-diferente-com-mais-de-trinta-e-dois-caracteres-789";
    private static final Instant NOW = Instant.parse("2026-12-24T12:00:00Z");
    private static final long EXPIRATION_SECONDS = 7200;

    private MutableClock clock;
    private JwtTokenProvider provider;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(NOW);
        provider = newProvider(SECRET);
    }

    private JwtTokenProvider newProvider(String secret) {
        AppProperties properties = new AppProperties(
                new AppProperties.Jwt(secret, EXPIRATION_SECONDS),
                new AppProperties.Order(30, 60000),
                new AppProperties.Loyalty(1),
                new AppProperties.Payment(false),
                new AppProperties.Pagination(10, 50)
        );
        return new JwtTokenProvider(properties, clock);
    }

    @Test
    @DisplayName("Deve emitir o token e fazer o parse devolvendo id, perfil e unidade")
    void shouldIssueAndParseToken() {
        AuthenticatedUser user = new AuthenticatedUser(42L, UserRole.GERENTE, 7L);

        IssuedToken issued = provider.issue(user);
        Optional<AuthenticatedUser> parsed = provider.parse(issued.value());

        assertFalse(issued.value().isBlank());
        assertEquals(EXPIRATION_SECONDS, issued.expiresInSeconds());
        assertTrue(parsed.isPresent());
        assertEquals(user, parsed.get());
    }

    @Test
    @DisplayName("Deve omitir unidadeId do token e devolver unidade nula para ADMIN")
    void shouldOmitUnitIdForAdmin() {
        AuthenticatedUser admin = new AuthenticatedUser(1L, UserRole.ADMIN, null);

        IssuedToken issued = provider.issue(admin);
        Optional<AuthenticatedUser> parsed = provider.parse(issued.value());

        assertTrue(parsed.isPresent());
        assertNull(parsed.get().unitId());
        assertFalse(payloadOf(issued.value()).contains("unidadeId"));
    }

    @Test
    @DisplayName("Deve emitir token apenas com as claims esperadas e sem dados pessoais")
    void shouldIssueTokenWithOnlyExpectedClaims() {
        IssuedToken issued = provider.issue(new AuthenticatedUser(42L, UserRole.GERENTE, 7L));

        String payload = payloadOf(issued.value());

        assertTrue(payload.contains("\"sub\":\"42\""));
        assertTrue(payload.contains("\"usuarioId\":42"));
        assertTrue(payload.contains("\"perfil\":\"GERENTE\""));
        assertTrue(payload.contains("\"unidadeId\":7"));
        assertFalse(payload.contains("@"));
        assertFalse(payload.contains("email"));
        assertFalse(payload.contains("nome"));
    }

    @Test
    @DisplayName("Deve assinar sempre com HS256, mesmo com segredo longo")
    void shouldAlwaysSignWithHs256() {
        IssuedToken issued = provider.issue(new AuthenticatedUser(1L, UserRole.CLIENTE, null));

        String header = new String(Base64.getUrlDecoder().decode(issued.value().split("\\.")[0]), StandardCharsets.UTF_8);

        assertTrue(header.contains("\"alg\":\"HS256\""));
    }

    @Test
    @DisplayName("Deve aceitar o token antes de expirar e rejeitar depois de expirar")
    void shouldRejectExpiredTokenAndAcceptBeforeExpiration() {
        IssuedToken issued = provider.issue(new AuthenticatedUser(42L, UserRole.COZINHA, 7L));

        clock.advance(Duration.ofSeconds(EXPIRATION_SECONDS - 1));
        assertTrue(provider.parse(issued.value()).isPresent());

        clock.advance(Duration.ofSeconds(2));
        assertTrue(provider.parse(issued.value()).isEmpty());
    }

    @Test
    @DisplayName("Deve rejeitar token adulterado")
    void shouldRejectTamperedToken() {
        IssuedToken issued = provider.issue(new AuthenticatedUser(42L, UserRole.GERENTE, 7L));

        assertTrue(provider.parse(tamperSignature(issued.value())).isEmpty());
    }

    @Test
    @DisplayName("Deve rejeitar token assinado com outro segredo")
    void shouldRejectTokenSignedWithAnotherSecret() {
        IssuedToken foreign = newProvider(OTHER_SECRET).issue(new AuthenticatedUser(42L, UserRole.ADMIN, null));

        assertTrue(provider.parse(foreign.value()).isEmpty());
    }

    @Test
    @DisplayName("Deve rejeitar token nulo, vazio, em branco ou malformado")
    void shouldRejectNullBlankAndMalformedTokens() {
        assertTrue(provider.parse(null).isEmpty());
        assertTrue(provider.parse("").isEmpty());
        assertTrue(provider.parse("   ").isEmpty());
        assertTrue(provider.parse("abc").isEmpty());
        assertTrue(provider.parse("aaa.bbb.ccc").isEmpty());
    }

    @Test
    @DisplayName("Deve rejeitar token sem assinatura (alg none)")
    void shouldRejectUnsignedToken() {
        Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
        String header = encoder.encodeToString("{\"alg\":\"none\"}".getBytes(StandardCharsets.UTF_8));
        String payload = encoder.encodeToString(
                ("{\"usuarioId\":1,\"perfil\":\"ADMIN\",\"exp\":" + (NOW.getEpochSecond() + 3600) + "}")
                        .getBytes(StandardCharsets.UTF_8));

        assertTrue(provider.parse(header + "." + payload + ".").isEmpty());
    }

    @Test
    @DisplayName("Deve rejeitar token assinado com a mesma chave, mas com algoritmo diferente de HS256")
    void shouldRejectTokenSignedWithDifferentHmacAlgorithm() {
        String hs384Token = craftToken(1L, "ADMIN", Jwts.SIG.HS384);

        assertTrue(provider.parse(hs384Token).isEmpty());
    }

    @Test
    @DisplayName("Deve rejeitar token válido com perfil desconhecido")
    void shouldRejectTokenWithUnknownRole() {
        assertTrue(provider.parse(craftToken(1L, "HACKER", Jwts.SIG.HS256)).isEmpty());
    }

    @Test
    @DisplayName("Deve rejeitar token válido sem a claim usuarioId")
    void shouldRejectTokenWithoutUserId() {
        assertTrue(provider.parse(craftToken(null, "ADMIN", Jwts.SIG.HS256)).isEmpty());
    }

    @Test
    @DisplayName("Deve aceitar token montado manualmente com HS256 e claims corretas (controle do helper de teste)")
    void shouldAcceptManuallyCraftedValidToken() {
        Optional<AuthenticatedUser> parsed = provider.parse(craftToken(5L, "ATENDENTE", Jwts.SIG.HS256));

        assertTrue(parsed.isPresent());
        assertEquals(new AuthenticatedUser(5L, UserRole.ATENDENTE, null), parsed.get());
    }

    // ---------------- helpers ----------------

    private static String craftToken(Long userId, String role, MacAlgorithm algorithm) {
        SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        JwtBuilder builder = Jwts.builder()
                .claim("perfil", role)
                .issuedAt(Date.from(NOW))
                .expiration(Date.from(NOW.plusSeconds(EXPIRATION_SECONDS)));
        if (userId != null) {
            builder.claim("usuarioId", userId);
        }
        return builder.signWith(key, algorithm).compact();
    }

    private static String payloadOf(String token) {
        return new String(Base64.getUrlDecoder().decode(token.split("\\.")[1]), StandardCharsets.UTF_8);
    }

    /** Troca um caractere no meio da assinatura (evita os bits de preenchimento do último caractere). */
    private static String tamperSignature(String token) {
        int position = token.lastIndexOf('.') + 6;
        char original = token.charAt(position);
        char replacement = original == 'A' ? 'B' : 'A';
        return token.substring(0, position) + replacement + token.substring(position + 1);
    }

    private static final class MutableClock extends Clock {

        private Instant current;

        MutableClock(Instant start) {
            this.current = start;
        }

        void advance(Duration duration) {
            current = current.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return current;
        }
    }
}
