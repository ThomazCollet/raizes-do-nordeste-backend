package br.com.raizesdonordeste.domain.entity;

import br.com.raizesdonordeste.domain.exception.BusinessRuleException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "unidades")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Unit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nome", nullable = false, length = 100)
    private String name;

    @Column(name = "cidade", nullable = false, length = 100)
    private String city;

    @Column(name = "ativa", nullable = false)
    private boolean active;

    public static Unit create(String name, String city) {
        validateNameAndCity(name, city);
        Unit unit = new Unit();
        unit.name = name.trim();
        unit.city = city.trim();
        unit.active = true;
        return unit;
    }

    public void update(String name, String city) {
        validateNameAndCity(name, city);
        this.name = name.trim();
        this.city = city.trim();
    }

    public void activate() {
        this.active = true;
    }

    public void deactivate() {
        this.active = false;
    }

    private static void validateNameAndCity(String name, String city) {
        if (name == null || name.isBlank()) {
            throw new BusinessRuleException("O nome da unidade não pode ser nulo ou vazio.");
        }
        if (city == null || city.isBlank()) {
            throw new BusinessRuleException("A cidade da unidade não pode ser nula ou vazia.");
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Unit other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
