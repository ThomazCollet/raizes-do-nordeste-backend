package br.com.raizesdonordeste.domain.exception;

import br.com.raizesdonordeste.domain.enums.OrderStatus;

public class InvalidStatusTransitionException extends DomainException {

    private static final String DEFAULT_CODE = "TRANSICAO_STATUS_INVALIDA";

    public InvalidStatusTransitionException(String message) {
        super(DEFAULT_CODE, message);
    }

    public InvalidStatusTransitionException(OrderStatus from, OrderStatus to) {
        super(DEFAULT_CODE, String.format("Transição de status inválida de %s para %s", from, to));
    }
}
