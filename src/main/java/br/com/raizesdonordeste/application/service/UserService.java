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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Objects;

@Service
public class UserService {

    private static final int BCRYPT_MAX_BYTES = 72;

    private final UserRepository userRepository;
    private final UnitRepository unitRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, UnitRepository unitRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.unitRepository = unitRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse registerClient(RegisterClientRequest request) {
        validateEmailAndPassword(request.email(), request.senha());
        User user = User.createClient(request.nome(), request.email(), passwordEncoder.encode(request.senha()));
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional
    public UserResponse createInternal(AuthenticatedUser actor, CreateInternalUserRequest request) {
        UserRole role = request.perfil();
        Long unitId = resolveUnitId(actor, role, request.unidadeId());
        validateEmailAndPassword(request.email(), request.senha());
        Unit unit = findUnit(unitId, role);

        User user = User.createInternal(
                request.nome(), request.email(), passwordEncoder.encode(request.senha()), role, unit);
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public UserResponse getMe(AuthenticatedUser actor) {
        return userRepository.findById(actor.id())
                .map(UserResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário", actor.id()));
    }

    /** Aplica o escopo de quem cria e devolve a unidade efetiva do novo usuário. */
    private Long resolveUnitId(AuthenticatedUser actor, UserRole role, Long requestedUnitId) {
        if (actor.role() == UserRole.ADMIN) {
            return requestedUnitId;
        }
        if (actor.role() != UserRole.GERENTE) {
            throw new OperationNotAllowedException("Perfil não autorizado a criar usuários internos.");
        }
        if (role != UserRole.ATENDENTE && role != UserRole.COZINHA) {
            throw new OperationNotAllowedException("Gerente só pode criar usuários ATENDENTE e COZINHA.");
        }
        if (requestedUnitId != null && !Objects.equals(requestedUnitId, actor.unitId())) {
            throw new OperationNotAllowedException("Gerente só pode criar usuários na própria unidade.");
        }
        return actor.unitId();
    }

    /** As regras de unidade obrigatória ou proibida por perfil ficam na entidade User. */
    private Unit findUnit(Long unitId, UserRole role) {
        if (unitId == null) {
            return null;
        }
        Unit unit = unitRepository.findById(unitId)
                .orElseThrow(() -> new ResourceNotFoundException("Unidade", unitId));
        if (role.requiresUnit() && !unit.isActive()) {
            throw new BusinessRuleException("Unidade inativa.");
        }
        return unit;
    }

    private void validateEmailAndPassword(String email, String password) {
        if (userRepository.existsByEmail(email.trim().toLowerCase(Locale.ROOT))) {
            throw new ResourceConflictException("EMAIL_JA_CADASTRADO", "E-mail já cadastrado.");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            throw new BusinessRuleException("A senha não pode exceder 72 bytes em UTF-8.");
        }
    }
}
