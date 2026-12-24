package br.com.raizesdonordeste.domain.exception;

public class InvalidCredentialsException extends DomainException {

    private static final String DEFAULT_CODE = "CREDENCIAIS_INVALIDAS";
    private static final String DEFAULT_MESSAGE = "E-mail ou senha inválidos.";

    public InvalidCredentialsException() {
        super(DEFAULT_CODE, DEFAULT_MESSAGE);
    }

    public InvalidCredentialsException(String message) {
        super(DEFAULT_CODE, message);
    }
}
