package br.com.raizesdonordeste.domain.exception;

public class BusinessRuleException extends DomainException {

    private static final String DEFAULT_CODE = "REGRA_NEGOCIO_VIOLADA";

    public BusinessRuleException(String message) {
        super(DEFAULT_CODE, message);
    }
}
