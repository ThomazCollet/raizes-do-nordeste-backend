package br.com.raizesdonordeste.application.security;

import br.com.raizesdonordeste.domain.exception.OperationNotAllowedException;
import org.springframework.stereotype.Component;

/**
 * Regra de escopo por unidade (Decisão 5): ADMIN enxerga a rede inteira;
 * perfis internos só acessam a própria unidade; CLIENTE nunca passa por esta política.
 */
@Component
public class UnitAccessPolicy {

    private static final String ACCESS_DENIED_MESSAGE = "Acesso restrito à unidade do usuário.";

    public void assertSameUnitOrAdmin(AuthenticatedUser actor, Long unitId) {
        if (actor == null) {
            throw new OperationNotAllowedException(ACCESS_DENIED_MESSAGE);
        }
        if (actor.isAdmin()) {
            return;
        }
        if (actor.isInternalStaff() && actor.belongsToUnit(unitId)) {
            return;
        }
        throw new OperationNotAllowedException(ACCESS_DENIED_MESSAGE);
    }
}
