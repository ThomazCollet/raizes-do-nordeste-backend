package br.com.raizesdonordeste.infrastructure.security;

import br.com.raizesdonordeste.api.exception.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.List;

/**
 * Escreve o JSON de erro padrão (RNF-05) direto na resposta. Necessário porque o
 * {@code @RestControllerAdvice} não captura exceções lançadas dentro da cadeia de filtros do Spring Security.
 */
@Component
public class SecurityErrorWriter {

    private final ObjectMapper objectMapper;
    private final Clock clock;

    public SecurityErrorWriter(ObjectMapper objectMapper, Clock clock) {
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    public void write(HttpServletRequest request, HttpServletResponse response,
                      HttpStatus status, String error, String message) throws IOException {
        ErrorResponse body = ErrorResponse.of(
                error, message, List.of(), clock.instant(), request.getRequestURI(), MDC.get("requestId"));

        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getOutputStream(), body);
    }
}
