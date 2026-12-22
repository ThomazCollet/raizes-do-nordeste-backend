package br.com.raizesdonordeste.domain.exception;

public class InsufficientStockException extends DomainException {

    private static final String DEFAULT_CODE = "ESTOQUE_INSUFICIENTE";

    public InsufficientStockException(String message) {
        super(DEFAULT_CODE, message);
    }

    public InsufficientStockException(String productName, int available, int requested) {
        super(DEFAULT_CODE, String.format("Estoque insuficiente para o produto '%s'. Disponível: %d, Solicitado: %d", productName, available, requested));
    }
}
