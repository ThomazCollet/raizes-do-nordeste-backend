package br.com.raizesdonordeste.domain.enums;

public enum UserRole {
    CLIENTE,
    ATENDENTE,
    COZINHA,
    GERENTE,
    ADMIN;

    public boolean requiresUnit() {
        return this == ATENDENTE || this == COZINHA || this == GERENTE;
    }
}
