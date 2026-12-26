package br.com.raizesdonordeste.infrastructure.security;

import br.com.raizesdonordeste.application.config.AppProperties;
import br.com.raizesdonordeste.application.port.TokenProvider;
import br.com.raizesdonordeste.application.security.AuthenticatedUser;
import br.com.raizesdonordeste.domain.enums.UserRole;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtBuilder;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Date;
import java.util.Objects;
import java.util.Optional;

/**
 * JWT stateless assinado com HS256 (Decisão 15). Todo o tempo vem do {@link Clock} injetado.
 * O token carrega apenas id, perfil e unidade: nenhum dado pessoal (minimização LGPD).
 */
@Component
public class JwtTokenProvider implements TokenProvider {

    static final String CLAIM_USER_ID = "usuarioId";
    static final String CLAIM_ROLE = "perfil";
    static final String CLAIM_UNIT_ID = "unidadeId";
    private static final String EXPECTED_ALGORITHM = "HS256";

    private final SecretKey key;
    private final long expirationSeconds;
    private final Clock clock;
    private final JwtParser parser;

    public JwtTokenProvider(AppProperties properties, Clock clock) {
        if (properties.jwt().expirationSeconds() <= 0) {
            throw new IllegalArgumentException("A expiração do JWT deve ser maior que zero.");
        }
        this.key = Keys.hmacShaKeyFor(properties.jwt().secret().getBytes(StandardCharsets.UTF_8));
        this.expirationSeconds = properties.jwt().expirationSeconds();
        this.clock = clock;
        this.parser = Jwts.parser()
                .verifyWith(key)
                .clock(() -> Date.from(clock.instant()))
                .build();
    }

    @Override
    public IssuedToken issue(AuthenticatedUser user) {
        Objects.requireNonNull(user, "O usuário é obrigatório para emitir o token.");
        Objects.requireNonNull(user.id(), "O id do usuário é obrigatório para emitir o token.");
        Objects.requireNonNull(user.role(), "O perfil do usuário é obrigatório para emitir o token.");

        Instant issuedAt = clock.instant();
        Instant expiresAt = issuedAt.plusSeconds(expirationSeconds);

        JwtBuilder builder = Jwts.builder()
                .subject(String.valueOf(user.id()))
                .claim(CLAIM_USER_ID, user.id())
                .claim(CLAIM_ROLE, user.role().name())
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(expiresAt));
        if (user.unitId() != null) {
            builder.claim(CLAIM_UNIT_ID, user.unitId());
        }

        // Algoritmo explícito: sem ele o JJWT escolhe HS384/HS512 conforme o tamanho do segredo.
        String token = builder.signWith(key, Jwts.SIG.HS256).compact();
        return new IssuedToken(token, expirationSeconds);
    }

    @Override
    public Optional<AuthenticatedUser> parse(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        try {
            Jws<Claims> jws = parser.parseSignedClaims(token);
            if (!EXPECTED_ALGORITHM.equals(jws.getHeader().getAlgorithm())) {
                return Optional.empty();
            }
            return toAuthenticatedUser(jws.getPayload());
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private Optional<AuthenticatedUser> toAuthenticatedUser(Claims claims) {
        Long userId = asLong(claims.get(CLAIM_USER_ID));
        String role = claims.get(CLAIM_ROLE, String.class);
        if (userId == null || role == null) {
            return Optional.empty();
        }
        Long unitId = asLong(claims.get(CLAIM_UNIT_ID));
        return Optional.of(new AuthenticatedUser(userId, UserRole.valueOf(role), unitId));
    }

    private static Long asLong(Object value) {
        return value instanceof Number number ? number.longValue() : null;
    }
}
