package br.com.raizesdonordeste.application.security;

import br.com.raizesdonordeste.domain.entity.User;
import br.com.raizesdonordeste.domain.enums.UserRole;

import java.util.Objects;

/**
 * Identidade do usuário autenticado extraída do token JWT.
 * Carrega apenas o necessário para autorização (sem e-mail nem outros dados pessoais).
 */
public record AuthenticatedUser(Long id, UserRole role, Long unitId) {

    public static AuthenticatedUser from(User user) {
        Objects.requireNonNull(user, "O usuário é obrigatório.");
        Long unitId = user.getUnit() != null ? user.getUnit().getId() : null;
        return new AuthenticatedUser(user.getId(), user.getRole(), unitId);
    }

    public boolean isAdmin() {
        return role == UserRole.ADMIN;
    }

    public boolean isInternalStaff() {
        return role != null && role != UserRole.CLIENTE;
    }

    public boolean belongsToUnit(Long unitId) {
        return unitId != null && Objects.equals(this.unitId, unitId);
    }
}
