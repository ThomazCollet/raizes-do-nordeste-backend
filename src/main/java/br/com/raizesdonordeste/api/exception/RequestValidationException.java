package br.com.raizesdonordeste.api.exception;

import java.util.List;

public class RequestValidationException extends RuntimeException {

    private final List<ErrorDetail> details;

    public RequestValidationException(List<ErrorDetail> details) {
        super("Falha na validação da requisição.");
        this.details = details != null ? List.copyOf(details) : List.of();
    }

    public RequestValidationException(String field, String message) {
        super(message);
        this.details = List.of(new ErrorDetail(field, message));
    }

    public List<ErrorDetail> getDetails() {
        return details;
    }
}
