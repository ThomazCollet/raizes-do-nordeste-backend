package br.com.raizesdonordeste.api.dto.response;

import br.com.raizesdonordeste.domain.entity.Unit;

public record UnitResponse(
        Long id,
        String nome,
        String cidade,
        boolean ativa
) {
    public static UnitResponse from(Unit unit) {
        return new UnitResponse(
                unit.getId(),
                unit.getName(),
                unit.getCity(),
                unit.isActive()
        );
    }
}
