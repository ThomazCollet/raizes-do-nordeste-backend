package br.com.raizesdonordeste.domain.entity;

import br.com.raizesdonordeste.domain.enums.UserRole;
import br.com.raizesdonordeste.domain.exception.BusinessRuleException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.Locale;

@Entity
@Table(name = "usuarios")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User {

    public static final String ANONYMOUS_CLIENT_EMAIL = "cliente.anonimo@raizesdonordeste.local";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nome", nullable = false, length = 120)
    private String name;

    @Column(name = "email", nullable = false, length = 160, unique = true)
    private String email;

    @Column(name = "senha", nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "perfil", nullable = false, length = 20)
    private UserRole role;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "unidade_id")
    private Unit unit;

    @Column(name = "ativo", nullable = false)
    private boolean active;

    @CreationTimestamp
    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant createdAt;

    public static User createClient(String name, String email, String passwordHash) {
        validateBasicData(name, email, passwordHash);
        User user = new User();
        user.name = name.trim();
        user.email = normalizeEmail(email);
        user.passwordHash = passwordHash;
        user.role = UserRole.CLIENTE;
        user.unit = null;
        user.active = true;
        return user;
    }

    public static User createInternal(String name, String email, String passwordHash, UserRole role, Unit unit) {
        validateBasicData(name, email, passwordHash);
        if (role == null) {
            throw new BusinessRuleException("O perfil do usuário é obrigatório.");
        }
        if (role == UserRole.CLIENTE) {
            throw new BusinessRuleException("Usuários internos não podem possuir o perfil CLIENTE.");
        }
        if (role.requiresUnit() && unit == null) {
            throw new BusinessRuleException("Unidade é obrigatória para o perfil " + role + ".");
        }
        if (role == UserRole.ADMIN && unit != null) {
            throw new BusinessRuleException("Usuários com perfil ADMIN não devem estar vinculados a uma unidade.");
        }

        User user = new User();
        user.name = name.trim();
        user.email = normalizeEmail(email);
        user.passwordHash = passwordHash;
        user.role = role;
        user.unit = unit;
        user.active = true;
        return user;
    }

    public boolean isInternalStaff() {
        return this.role != UserRole.CLIENTE;
    }

    public boolean belongsToUnit(Long unitId) {
        if (this.unit == null || unitId == null) {
            return false;
        }
        return this.unit.getId() != null && this.unit.getId().equals(unitId);
    }

    public void activate() {
        this.active = true;
    }

    public void deactivate() {
        this.active = false;
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static void validateBasicData(String name, String email, String passwordHash) {
        if (name == null || name.isBlank()) {
            throw new BusinessRuleException("O nome do usuário não pode ser nulo ou vazio.");
        }
        if (email == null || email.isBlank()) {
            throw new BusinessRuleException("O e-mail do usuário não pode ser nulo ou vazio.");
        }
        if (passwordHash == null || passwordHash.isBlank()) {
            throw new BusinessRuleException("A senha não pode ser nula ou vazia.");
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof User other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
