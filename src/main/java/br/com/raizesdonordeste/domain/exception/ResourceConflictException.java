package br.com.raizesdonordeste.domain.exception;

public class ResourceConflictException extends DomainException {

    private static final String DEFAULT_CODE = "CONFLITO_RECURSO";

    public ResourceConflictException(String message) {
        super(DEFAULT_CODE, message);
    }

    public ResourceConflictException(String code, String message) {
        super(code, message);
    }
}
