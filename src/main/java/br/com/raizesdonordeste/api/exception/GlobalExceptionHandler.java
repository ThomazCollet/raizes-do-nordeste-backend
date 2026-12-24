package br.com.raizesdonordeste.api.exception;

import br.com.raizesdonordeste.domain.exception.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.InvalidFormatException;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private final Clock clock;

    public GlobalExceptionHandler(Clock clock) {
        this.clock = clock;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleMethodArgumentNotValid(MethodArgumentNotValidException ex, HttpServletRequest req) {
        List<ErrorDetail> details = new ArrayList<>();
        for (FieldError fe : ex.getBindingResult().getFieldErrors()) {
            details.add(new ErrorDetail(fe.getField(), fe.getDefaultMessage()));
        }
        for (ObjectError ge : ex.getBindingResult().getGlobalErrors()) {
            details.add(new ErrorDetail(ge.getObjectName(), ge.getDefaultMessage()));
        }
        return build(HttpStatus.UNPROCESSABLE_ENTITY, "VALIDACAO_FALHOU", "Um ou mais campos estão inválidos.", details, req);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(ConstraintViolationException ex, HttpServletRequest req) {
        List<ErrorDetail> details = ex.getConstraintViolations().stream()
                .map(v -> new ErrorDetail(extractPath(v.getPropertyPath()), v.getMessage()))
                .toList();
        return build(HttpStatus.UNPROCESSABLE_ENTITY, "VALIDACAO_FALHOU", "Erro de validação dos parâmetros.", details, req);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest req) {
        String msg = String.format("Valor '%s' é inválido para o parâmetro '%s'.", ex.getValue(), ex.getName());
        return build(HttpStatus.UNPROCESSABLE_ENTITY, "VALIDACAO_FALHOU", "Tipo de parâmetro inválido.", List.of(new ErrorDetail(ex.getName(), msg)), req);
    }
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleHttpMessageNotReadable(HttpMessageNotReadableException ex, HttpServletRequest req) {
        JacksonException je = findJacksonEx(ex.getCause());
        if (je != null && je.getPath() != null && !je.getPath().isEmpty()) {
            String field = buildJacksonPath(je.getPath());
            String msg = (je instanceof InvalidFormatException ife)
                    ? String.format("Valor '%s' é inválido para o campo '%s'.", ife.getValue(), field)
                    : String.format("Formato ou tipo inválido para o campo '%s'.", field);
            return build(HttpStatus.UNPROCESSABLE_ENTITY, "VALIDACAO_FALHOU", "Erro de desserialização JSON.", List.of(new ErrorDetail(field, msg)), req);
        }
        return build(HttpStatus.BAD_REQUEST, "JSON_MALFORMADO", "Requisição com corpo ausente ou JSON inválido.", List.of(), req);
    }

    @ExceptionHandler({ResourceNotFoundException.class, NoResourceFoundException.class})
    public ResponseEntity<ErrorResponse> handleNotFound(Exception ex, HttpServletRequest req) {
        return build(HttpStatus.NOT_FOUND, "RECURSO_NAO_ENCONTRADO", ex.getMessage(), List.of(), req);
    }

    @ExceptionHandler({
            InsufficientStockException.class,
            InvalidStatusTransitionException.class,
            ResourceConflictException.class
    })
    public ResponseEntity<ErrorResponse> handleConflict(DomainException ex, HttpServletRequest req) {
        return build(HttpStatus.CONFLICT, ex.getCode(), ex.getMessage(), List.of(), req);
    }

    @ExceptionHandler({
            OperationNotAllowedException.class,
            ConsentRequiredException.class
    })
    public ResponseEntity<ErrorResponse> handleForbiddenDomain(DomainException ex, HttpServletRequest req) {
        return build(HttpStatus.FORBIDDEN, ex.getCode(), ex.getMessage(), List.of(), req);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex, HttpServletRequest req) {
        return build(HttpStatus.FORBIDDEN, "ACESSO_NEGADO", "Acesso negado para o recurso solicitado.", List.of(), req);
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<ErrorResponse> handleBusinessRule(BusinessRuleException ex, HttpServletRequest req) {
        return build(HttpStatus.UNPROCESSABLE_ENTITY, ex.getCode(), ex.getMessage(), List.of(), req);
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ErrorResponse> handleInvalidCredentials(InvalidCredentialsException ex, HttpServletRequest req) {
        return build(HttpStatus.UNAUTHORIZED, ex.getCode(), ex.getMessage(), List.of(), req);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleAuthentication(AuthenticationException ex, HttpServletRequest req) {
        return build(HttpStatus.UNAUTHORIZED, "NAO_AUTENTICADO", "Credenciais de autenticação ausentes ou inválidas.", List.of(), req);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex, HttpServletRequest req) {
        return build(HttpStatus.METHOD_NOT_ALLOWED, "METODO_NAO_PERMITIDO", ex.getMessage(), List.of(), req);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneric(Exception ex, HttpServletRequest req) {
        String reqId = MDC.get("requestId");
        log.error("Erro interno inesperado [requestId={}]: {}", reqId, ex.getMessage(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "ERRO_INTERNO", "Ocorreu um erro interno no servidor.", List.of(), req);
    }

    private ResponseEntity<ErrorResponse> build(HttpStatus status, String err, String msg, List<ErrorDetail> details, HttpServletRequest req) {
        ErrorResponse body = ErrorResponse.of(err, msg, details, clock.instant(), req.getRequestURI(), MDC.get("requestId"));
        return ResponseEntity.status(status).body(body);
    }

    private JacksonException findJacksonEx(Throwable t) {
        for (Throwable curr = t; curr != null; curr = curr.getCause()) {
            if (curr instanceof JacksonException je) return je;
        }
        return null;
    }

    private String buildJacksonPath(List<JacksonException.Reference> refs) {
        if (refs == null || refs.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (JacksonException.Reference ref : refs) {
            if (ref.getPropertyName() != null) {
                if (!sb.isEmpty()) sb.append(".");
                sb.append(ref.getPropertyName());
            } else if (ref.getIndex() >= 0) {
                sb.append("[").append(ref.getIndex()).append("]");
            }
        }
        return sb.toString();
    }

    private String extractPath(Path path) {
        String nodeName = null;
        for (Path.Node node : path) nodeName = node.getName();
        return nodeName != null ? nodeName : path.toString();
    }
}
