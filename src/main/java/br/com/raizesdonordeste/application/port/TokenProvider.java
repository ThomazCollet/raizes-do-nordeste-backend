package br.com.raizesdonordeste.application.port;

import br.com.raizesdonordeste.application.security.AuthenticatedUser;

import java.util.Optional;

/**
 * Porta de emissão e validação de tokens de acesso. A implementação fica na infraestrutura.
 */
public interface TokenProvider {

    IssuedToken issue(AuthenticatedUser user);

    /**
     * Valida o token e devolve a identidade nele contida.
     * Nunca lança: token nulo, vazio, malformado, adulterado ou expirado resulta em Optional vazio.
     */
    Optional<AuthenticatedUser> parse(String token);

    record IssuedToken(String value, long expiresInSeconds) {
    }
}
