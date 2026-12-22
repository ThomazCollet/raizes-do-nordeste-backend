package br.com.raizesdonordeste.domain.exception;

public class ResourceNotFoundException extends DomainException {

    private static final String DEFAULT_CODE = "RECURSO_NAO_ENCONTRADO";

    public ResourceNotFoundException(String message) {
        super(DEFAULT_CODE, message);
    }

    public ResourceNotFoundException(String resourceName, Object identifier) {
        super(DEFAULT_CODE, String.format("%s não encontrado(a) com a identificação: %s", resourceName, identifier));
    }
}
