package br.com.raizesdonordeste.application.security;

import br.com.raizesdonordeste.domain.enums.UserRole;
import br.com.raizesdonordeste.domain.exception.OperationNotAllowedException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.*;

class UnitAccessPolicyTest {

    private static final Long OWN_UNIT = 10L;
    private static final Long OTHER_UNIT = 20L;

    private final UnitAccessPolicy policy = new UnitAccessPolicy();

    @Test
    @DisplayName("ADMIN deve passar em qualquer unidade")
    void adminShouldPassInAnyUnit() {
        AuthenticatedUser admin = new AuthenticatedUser(1L, UserRole.ADMIN, null);

        assertDoesNotThrow(() -> policy.assertSameUnitOrAdmin(admin, OWN_UNIT));
        assertDoesNotThrow(() -> policy.assertSameUnitOrAdmin(admin, OTHER_UNIT));
    }

    @ParameterizedTest
    @EnumSource(value = UserRole.class, names = {"ATENDENTE", "COZINHA", "GERENTE"})
    @DisplayName("Perfis internos devem passar na própria unidade")
    void internalStaffShouldPassInOwnUnit(UserRole role) {
        AuthenticatedUser staff = new AuthenticatedUser(2L, role, OWN_UNIT);

        assertDoesNotThrow(() -> policy.assertSameUnitOrAdmin(staff, OWN_UNIT));
    }

    @ParameterizedTest
    @EnumSource(value = UserRole.class, names = {"ATENDENTE", "COZINHA", "GERENTE"})
    @DisplayName("Perfis internos devem falhar em outra unidade")
    void internalStaffShouldFailInOtherUnit(UserRole role) {
        AuthenticatedUser staff = new AuthenticatedUser(2L, role, OWN_UNIT);

        OperationNotAllowedException exception = assertThrows(OperationNotAllowedException.class,
                () -> policy.assertSameUnitOrAdmin(staff, OTHER_UNIT));
        assertEquals("Acesso restrito à unidade do usuário.", exception.getMessage());
    }

    @Test
    @DisplayName("Perfil interno deve falhar quando a unidade consultada for nula")
    void internalStaffShouldFailWhenUnitIsNull() {
        AuthenticatedUser manager = new AuthenticatedUser(2L, UserRole.GERENTE, OWN_UNIT);

        assertThrows(OperationNotAllowedException.class, () -> policy.assertSameUnitOrAdmin(manager, null));
    }

    @Test
    @DisplayName("CLIENTE deve sempre falhar")
    void clientShouldAlwaysFail() {
        AuthenticatedUser client = new AuthenticatedUser(3L, UserRole.CLIENTE, null);

        assertThrows(OperationNotAllowedException.class, () -> policy.assertSameUnitOrAdmin(client, OWN_UNIT));
        assertThrows(OperationNotAllowedException.class, () -> policy.assertSameUnitOrAdmin(client, null));
    }

    @Test
    @DisplayName("Ator nulo deve falhar")
    void nullActorShouldFail() {
        assertThrows(OperationNotAllowedException.class, () -> policy.assertSameUnitOrAdmin(null, OWN_UNIT));
    }
}
