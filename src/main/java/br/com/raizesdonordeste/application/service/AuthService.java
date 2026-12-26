package br.com.raizesdonordeste.application.service;

import br.com.raizesdonordeste.api.dto.request.LoginRequest;
import br.com.raizesdonordeste.api.dto.response.LoginResponse;
import br.com.raizesdonordeste.api.dto.response.UserResponse;
import br.com.raizesdonordeste.application.port.TokenProvider;
import br.com.raizesdonordeste.application.security.AuthenticatedUser;
import br.com.raizesdonordeste.domain.entity.User;
import br.com.raizesdonordeste.domain.exception.InvalidCredentialsException;
import br.com.raizesdonordeste.domain.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService {

    private static final String TOKEN_TYPE = "Bearer";
    private static final int BCRYPT_MAX_BYTES = 72;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenProvider tokenProvider;
    private final String dummyHash;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, TokenProvider tokenProvider) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenProvider = tokenProvider;
        this.dummyHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmail(email).orElse(null);

        // O BCrypt roda mesmo sem usuário (hash fictício), para igualar o tempo de resposta.
        String hash = user != null ? user.getPasswordHash() : dummyHash;
        // Acima de 72 bytes nenhuma senha cadastrada é possível; o BCrypt não deve recebê-la.
        boolean passwordMatches = request.senha().getBytes(StandardCharsets.UTF_8).length <= BCRYPT_MAX_BYTES
                && passwordEncoder.matches(request.senha(), hash);

        if (user == null || !passwordMatches || !user.isActive()) {
            throw new InvalidCredentialsException();
        }

        TokenProvider.IssuedToken token = tokenProvider.issue(AuthenticatedUser.from(user));
        return new LoginResponse(token.value(), TOKEN_TYPE, token.expiresInSeconds(), UserResponse.from(user));
    }
}
