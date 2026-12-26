package br.com.raizesdonordeste.application.service;

import br.com.raizesdonordeste.api.dto.request.CreateInternalUserRequest;
import br.com.raizesdonordeste.api.dto.request.RegisterClientRequest;
import br.com.raizesdonordeste.api.dto.response.UserResponse;
import br.com.raizesdonordeste.application.security.AuthenticatedUser;
import br.com.raizesdonordeste.domain.entity.Unit;
import br.com.raizesdonordeste.domain.entity.User;
import br.com.raizesdonordeste.domain.enums.UserRole;
import br.com.raizesdonordeste.domain.exception.BusinessRuleException;
import br.com.raizesdonordeste.domain.exception.OperationNotAllowedException;
import br.com.raizesdonordeste.domain.exception.ResourceConflictException;
import br.com.raizesdonordeste.domain.exception.ResourceNotFoundException;
import br.com.raizesdonordeste.domain.repository.UnitRepository;
import br.com.raizesdonordeste.domain.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    private static final AuthenticatedUser ADMIN = new AuthenticatedUser(1L, UserRole.ADMIN, null);
    private static final AuthenticatedUser MANAGER = new AuthenticatedUser(2L, UserRole.GERENTE, 10L);

    @Mock private UserRepository userRepository;
    @Mock private UnitRepository unitRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @InjectMocks private UserService userService;

    private Unit unit(Long id) {
        Unit unit = Unit.create("Recife", "Recife");
        ReflectionTestUtils.setField(unit, "id", id);
        return unit;
    }

    private CreateInternalUserRequest request(UserRole role, Long unitId) {
        return new CreateInternalUserRequest("Ana", "ana@email.com", "senha1234", role, unitId);
    }

    private void stubSave() {
        when(passwordEncoder.encode("senha1234")).thenReturn("hash-bcrypt");
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void shouldRegisterClientWithLowercaseEmailAndHashedPassword() {
        stubSave();

        UserResponse response = userService.registerClient(
                new RegisterClientRequest("Ana", "ANA@Email.com", "senha1234"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertEquals(UserRole.CLIENTE, response.perfil());
        assertEquals("ana@email.com", response.email());
        assertEquals("hash-bcrypt", saved.getValue().getPasswordHash());
        assertNotEquals("senha1234", saved.getValue().getPasswordHash());
        verify(userRepository).existsByEmail("ana@email.com");
    }

    @Test
    void shouldRejectDuplicatedEmail() {
        when(userRepository.existsByEmail("ana@email.com")).thenReturn(true);
        RegisterClientRequest request = new RegisterClientRequest("Ana", "Ana@email.com", "senha1234");

        ResourceConflictException ex = assertThrows(ResourceConflictException.class,
                () -> userService.registerClient(request));

        assertEquals("EMAIL_JA_CADASTRADO", ex.getCode());
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldRejectPasswordAbove72Bytes() {
        // 37 caracteres, 74 bytes em UTF-8
        RegisterClientRequest request = new RegisterClientRequest("Ana", "ana@email.com", "é".repeat(37));

        assertThrows(BusinessRuleException.class, () -> userService.registerClient(request));

        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void adminShouldCreateManagerWithUnit() {
        stubSave();
        when(unitRepository.findById(10L)).thenReturn(Optional.of(unit(10L)));

        UserResponse response = userService.createInternal(ADMIN, request(UserRole.GERENTE, 10L));

        assertEquals(UserRole.GERENTE, response.perfil());
        assertEquals(10L, response.unidadeId());
    }

    @Test
    void adminShouldCreateAdminWithoutUnit() {
        stubSave();

        UserResponse response = userService.createInternal(ADMIN, request(UserRole.ADMIN, null));

        assertEquals(UserRole.ADMIN, response.perfil());
        assertNull(response.unidadeId());
        verifyNoInteractions(unitRepository);
    }

    @Test
    void managerShouldCreateAttendantInOwnUnitByDefault() {
        stubSave();
        when(unitRepository.findById(10L)).thenReturn(Optional.of(unit(10L)));

        UserResponse response = userService.createInternal(MANAGER, request(UserRole.ATENDENTE, null));

        assertEquals(UserRole.ATENDENTE, response.perfil());
        assertEquals(10L, response.unidadeId());
    }

    @Test
    void managerShouldNotCreateManager() {
        assertThrows(OperationNotAllowedException.class,
                () -> userService.createInternal(MANAGER, request(UserRole.GERENTE, 10L)));

        verify(userRepository, never()).save(any());
    }

    @Test
    void managerShouldNotCreateInAnotherUnit() {
        assertThrows(OperationNotAllowedException.class,
                () -> userService.createInternal(MANAGER, request(UserRole.COZINHA, 20L)));

        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldRejectUnknownUnit() {
        when(unitRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> userService.createInternal(ADMIN, request(UserRole.ATENDENTE, 99L)));
    }

    @Test
    void shouldRejectInactiveUnit() {
        Unit inactive = unit(10L);
        inactive.deactivate();
        when(unitRepository.findById(10L)).thenReturn(Optional.of(inactive));

        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> userService.createInternal(ADMIN, request(UserRole.ATENDENTE, 10L)));

        assertEquals("Unidade inativa.", ex.getMessage());
    }

    @Test
    void shouldReturnAuthenticatedUser() {
        User user = User.createClient("Ana", "ana@email.com", "hash");
        ReflectionTestUtils.setField(user, "id", 5L);
        when(userRepository.findById(5L)).thenReturn(Optional.of(user));

        UserResponse response = userService.getMe(new AuthenticatedUser(5L, UserRole.CLIENTE, null));

        assertEquals(5L, response.id());
        assertEquals("ana@email.com", response.email());
    }
}
