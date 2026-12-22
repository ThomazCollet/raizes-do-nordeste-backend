package br.com.raizesdonordeste.domain.exception;

public class OperationNotAllowedException extends DomainException {

    private static final String DEFAULT_CODE = "OPERACAO_NAO_PERMITIDA";

    public OperationNotAllowedException(String message) {
        super(DEFAULT_CODE, message);
    }
}
