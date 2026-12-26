package br.com.raizesdonordeste.api.dto.response;

import br.com.raizesdonordeste.domain.entity.User;
import br.com.raizesdonordeste.domain.enums.UserRole;

import java.time.Instant;

/** Nunca inclui o hash da senha. */
public record UserResponse(
        Long id,
        String nome,
        String email,
        UserRole perfil,
        Long unidadeId,
        boolean ativo,
        Instant criadoEm
) {

    public static UserResponse from(User user) {
        Long unitId = user.getUnit() != null ? user.getUnit().getId() : null;
        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                unitId,
                user.isActive(),
                user.getCreatedAt());
    }
}
