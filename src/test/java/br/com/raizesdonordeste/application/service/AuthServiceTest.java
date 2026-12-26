package br.com.raizesdonordeste.application.service;

import br.com.raizesdonordeste.api.dto.request.LoginRequest;
import br.com.raizesdonordeste.api.dto.response.LoginResponse;
import br.com.raizesdonordeste.application.port.TokenProvider;
import br.com.raizesdonordeste.application.security.AuthenticatedUser;
import br.com.raizesdonordeste.domain.entity.User;
import br.com.raizesdonordeste.domain.enums.UserRole;
import br.com.raizesdonordeste.domain.exception.InvalidCredentialsException;
import br.com.raizesdonordeste.domain.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String EMAIL = "maria@email.com";

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private TokenProvider tokenProvider;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        when(passwordEncoder.encode(anyString())).thenReturn("hash-ficticio");
        authService = new AuthService(userRepository, passwordEncoder, tokenProvider);
    }

    private User user() {
        User user = User.createClient("Maria", EMAIL, "hash-real");
        ReflectionTestUtils.setField(user, "id", 1L);
        return user;
    }

    private String failureMessage(String email, String password) {
        LoginRequest request = new LoginRequest(email, password);
        return assertThrows(InvalidCredentialsException.class, () -> authService.login(request)).getMessage();
    }

    @Test
    void shouldLoginAndIssueBearerToken() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user()));
        when(passwordEncoder.matches("senha1234", "hash-real")).thenReturn(true);
        when(tokenProvider.issue(new AuthenticatedUser(1L, UserRole.CLIENTE, null)))
                .thenReturn(new TokenProvider.IssuedToken("token", 7200));

        LoginResponse response = authService.login(new LoginRequest(" MARIA@Email.com ", "senha1234"));

        assertEquals("token", response.accessToken());
        assertEquals("Bearer", response.tokenType());
        assertEquals(7200, response.expiresIn());
        assertEquals(EMAIL, response.usuario().email());
    }

    @Test
    void shouldRunDummyMatchWhenEmailDoesNotExist() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

        failureMessage(EMAIL, "senha1234");

        verify(passwordEncoder).matches("senha1234", "hash-ficticio");
        verifyNoInteractions(tokenProvider);
    }

    @Test
    void shouldRejectInactiveUser() {
        User user = user();
        user.deactivate();
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("senha1234", "hash-real")).thenReturn(true);

        failureMessage(EMAIL, "senha1234");

        verifyNoInteractions(tokenProvider);
    }

    @Test
    void shouldRejectWrongPassword() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user()));
        when(passwordEncoder.matches("errada", "hash-real")).thenReturn(false);

        failureMessage(EMAIL, "errada");

        verifyNoInteractions(tokenProvider);
    }

    @Test
    void shouldUseSameMessageForAllFailures() {
        User inactive = user();
        inactive.deactivate();
        when(userRepository.findByEmail("nao@existe.com")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("inativo@email.com")).thenReturn(Optional.of(inactive));
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user()));
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(false);

        String unknown = failureMessage("nao@existe.com", "x");

        assertEquals(unknown, failureMessage("inativo@email.com", "x"));
        assertEquals(unknown, failureMessage(EMAIL, "x"));
    }

    @Test
    void shouldRejectPasswordAbove72BytesWithoutCallingBcrypt() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user()));

        failureMessage(EMAIL, "a".repeat(73));

        verify(passwordEncoder, never()).matches(anyString(), anyString());
    }
}
