package br.com.raizesdonordeste.domain.exception;

public class ConsentRequiredException extends DomainException {

    private static final String DEFAULT_CODE = "CONSENTIMENTO_OBRIGATORIO";

    public ConsentRequiredException(String message) {
        super(DEFAULT_CODE, message);
    }
}
