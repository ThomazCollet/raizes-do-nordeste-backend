package br.com.raizesdonordeste.api.exception;

import br.com.raizesdonordeste.domain.exception.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DatabindException;
import tools.jackson.databind.exc.InvalidFormatException;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private static final String VALIDATION_ERROR = "VALIDACAO_FALHOU";
    private static final String DEFAULT_VALIDATION_MESSAGE = "Valor inválido.";

    private final Clock clock;

    public GlobalExceptionHandler(Clock clock) {
        this.clock = clock;
    }

    // ------------------------------------------------------------------
    // Validação (422)
    // ------------------------------------------------------------------

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpServletRequest req) {
        List<ErrorDetail> details = new ArrayList<>();
        for (FieldError fe : ex.getBindingResult().getFieldErrors()) {
            details.add(new ErrorDetail(fe.getField(), fe.getDefaultMessage()));
        }
        for (ObjectError ge : ex.getBindingResult().getGlobalErrors()) {
            details.add(new ErrorDetail(ge.getObjectName(), ge.getDefaultMessage()));
        }
        return build(HttpStatus.UNPROCESSABLE_ENTITY, VALIDATION_ERROR, "Um ou mais campos estão inválidos.", details,
                req);
    }

    /**
     * Constraints declaradas direto em parâmetros de controller
     * (@RequestParam, @PathVariable...).
     * Desde o Spring 6.1 a validação de método lança esta exceção, e não
     * ConstraintViolationException.
     */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorResponse> handleHandlerMethodValidation(HandlerMethodValidationException ex,
            HttpServletRequest req) {
        List<ErrorDetail> details = new ArrayList<>();
        for (ParameterValidationResult result : ex.getParameterValidationResults()) {
            if (result instanceof ParameterErrors errors) {
                for (FieldError fe : errors.getFieldErrors()) {
                    details.add(new ErrorDetail(fe.getField(), messageOf(fe)));
                }
                for (ObjectError ge : errors.getGlobalErrors()) {
                    details.add(new ErrorDetail(parameterName(result), messageOf(ge)));
                }
            } else {
                String field = parameterName(result);
                for (MessageSourceResolvable error : result.getResolvableErrors()) {
                    details.add(new ErrorDetail(field, messageOf(error)));
                }
            }
        }
        return build(HttpStatus.UNPROCESSABLE_ENTITY, VALIDATION_ERROR, "Um ou mais parâmetros estão inválidos.",
                details, req);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(ConstraintViolationException ex,
            HttpServletRequest req) {
        List<ErrorDetail> details = ex.getConstraintViolations().stream()
                .map(v -> new ErrorDetail(extractPath(v.getPropertyPath()), v.getMessage()))
                .toList();
        return build(HttpStatus.UNPROCESSABLE_ENTITY, VALIDATION_ERROR, "Erro de validação dos parâmetros.", details,
                req);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex,
            HttpServletRequest req) {
        String msg = String.format("Valor '%s' é inválido para o parâmetro '%s'.", ex.getValue(), ex.getName());
        return build(HttpStatus.UNPROCESSABLE_ENTITY, VALIDATION_ERROR, "Tipo de parâmetro inválido.",
                List.of(new ErrorDetail(ex.getName(), msg)), req);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingParameter(MissingServletRequestParameterException ex,
            HttpServletRequest req) {
        String msg = String.format("O parâmetro '%s' é obrigatório.", ex.getParameterName());
        return build(HttpStatus.UNPROCESSABLE_ENTITY, VALIDATION_ERROR, "Parâmetro obrigatório ausente.",
                List.of(new ErrorDetail(ex.getParameterName(), msg)), req);
    }

    @ExceptionHandler(RequestValidationException.class)
    public ResponseEntity<ErrorResponse> handleRequestValidation(RequestValidationException ex,
            HttpServletRequest req) {
        return build(HttpStatus.UNPROCESSABLE_ENTITY, VALIDATION_ERROR, "Um ou mais parâmetros estão inválidos.",
                ex.getDetails(), req);
    }

    /**
     * Distingue pelo TIPO da exceção do Jackson, e não pela presença de path:
     * erro de sintaxe em objeto aninhado também chega com path preenchido.
     * DatabindException = JSON legível com valor incompatível (422);
     * qualquer outro caso (sintaxe inválida, corpo ausente) = 400.
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
            HttpServletRequest req) {
        JacksonException je = findJacksonEx(ex.getCause());
        if (je instanceof DatabindException) {
            String field = buildJacksonPath(je.getPath());
            if (field.isEmpty()) {
                field = "corpo";
            }
            String msg = (je instanceof InvalidFormatException ife)
                    ? String.format("Valor '%s' é inválido para o campo '%s'.", ife.getValue(), field)
                    : String.format("Formato ou tipo inválido para o campo '%s'.", field);
            return build(HttpStatus.UNPROCESSABLE_ENTITY, VALIDATION_ERROR, "Erro de desserialização JSON.",
                    List.of(new ErrorDetail(field, msg)), req);
        }
        return build(HttpStatus.BAD_REQUEST, "JSON_MALFORMADO", "Requisição com corpo ausente ou JSON inválido.",
                List.of(), req);
    }

    // ------------------------------------------------------------------
    // Não encontrado (404), conflito (409), proibido (403), regra de negócio (422)
    // ------------------------------------------------------------------

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(ResourceNotFoundException ex, HttpServletRequest req) {
        return build(HttpStatus.NOT_FOUND, "RECURSO_NAO_ENCONTRADO", ex.getMessage(), List.of(), req);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResourceFound(NoResourceFoundException ex, HttpServletRequest req) {
        return build(HttpStatus.NOT_FOUND, "RECURSO_NAO_ENCONTRADO", "Recurso não encontrado.", List.of(), req);
    }

    @ExceptionHandler({
            InsufficientStockException.class,
            InvalidStatusTransitionException.class,
            ResourceConflictException.class
    })
    public ResponseEntity<ErrorResponse> handleConflict(DomainException ex, HttpServletRequest req) {
        return build(HttpStatus.CONFLICT, ex.getCode(), ex.getMessage(), List.of(), req);
    }

    /**
     * Rede de segurança para violações de integridade que escapam das validações do
     * service
     * (por exemplo, e-mail duplicado em corrida entre duas requisições). Não expõe
     * SQL nem nomes de constraint.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataIntegrity(DataIntegrityViolationException ex,
            HttpServletRequest req) {
        log.warn("Violação de integridade de dados [requestId={}]: {}", MDC.get("requestId"),
                ex.getMostSpecificCause().getMessage());
        return build(HttpStatus.CONFLICT, "CONFLITO_DE_DADOS",
                "A operação viola uma restrição de integridade dos dados.", List.of(), req);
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

    // ------------------------------------------------------------------
    // Autenticação (401) e protocolo HTTP (405 e demais 4xx do framework)
    // ------------------------------------------------------------------

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ErrorResponse> handleInvalidCredentials(InvalidCredentialsException ex,
            HttpServletRequest req) {
        return build(HttpStatus.UNAUTHORIZED, ex.getCode(), ex.getMessage(), List.of(), req);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleAuthentication(AuthenticationException ex, HttpServletRequest req) {
        return build(HttpStatus.UNAUTHORIZED, "NAO_AUTENTICADO", "Credenciais de autenticação ausentes ou inválidas.",
                List.of(), req);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex,
            HttpServletRequest req) {
        return build(HttpStatus.METHOD_NOT_ALLOWED, "METODO_NAO_PERMITIDO", ex.getMessage(), List.of(), req);
    }

    /**
     * Último recurso. Exceções 4xx do próprio framework (415, 406 etc.) mantêm o
     * status original;
     * qualquer outra vira 500 genérico, sem vazar detalhes internos.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneric(Exception ex, HttpServletRequest req) {
        if (ex instanceof org.springframework.web.ErrorResponse frameworkError
                && frameworkError.getStatusCode().is4xxClientError()) {
            return handleFrameworkClientError(frameworkError.getStatusCode(), req);
        }
        log.error("Erro interno inesperado [requestId={}]: {}", MDC.get("requestId"), ex.getMessage(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "ERRO_INTERNO", "Ocorreu um erro interno no servidor.",
                List.of(), req);
    }

    private ResponseEntity<ErrorResponse> handleFrameworkClientError(HttpStatusCode status, HttpServletRequest req) {
        return switch (status.value()) {
            case 406 -> build(status, "MEDIA_TYPE_NAO_ACEITO", "O formato de resposta solicitado não é suportado.",
                    List.of(), req);
            case 415 -> build(status, "MEDIA_TYPE_NAO_SUPORTADO", "O formato do conteúdo enviado não é suportado.",
                    List.of(), req);
            default -> build(status, "REQUISICAO_INVALIDA", "A requisição é inválida.", List.of(), req);
        };
    }

    // ------------------------------------------------------------------
    // Utilitários
    // ------------------------------------------------------------------

    private ResponseEntity<ErrorResponse> build(HttpStatusCode status, String err, String msg,
            List<ErrorDetail> details, HttpServletRequest req) {
        ErrorResponse body = ErrorResponse.of(err, msg, details, clock.instant(), req.getRequestURI(),
                MDC.get("requestId"));
        return ResponseEntity.status(status).body(body);
    }

    private JacksonException findJacksonEx(Throwable t) {
        for (Throwable curr = t; curr != null; curr = curr.getCause()) {
            if (curr instanceof JacksonException je) {
                return je;
            }
        }
        return null;
    }

    private String buildJacksonPath(List<JacksonException.Reference> refs) {
        if (refs == null || refs.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (JacksonException.Reference ref : refs) {
            if (ref.getPropertyName() != null) {
                if (!sb.isEmpty()) {
                    sb.append(".");
                }
                sb.append(ref.getPropertyName());
            } else if (ref.getIndex() >= 0) {
                sb.append("[").append(ref.getIndex()).append("]");
            }
        }
        return sb.toString();
    }

    private String extractPath(Path path) {
        String nodeName = null;
        for (Path.Node node : path) {
            nodeName = node.getName();
        }
        return nodeName != null ? nodeName : path.toString();
    }

    private String parameterName(ParameterValidationResult result) {
        String name = result.getMethodParameter().getParameterName();
        return name != null ? name : "parametro";
    }

    private String messageOf(MessageSourceResolvable error) {
        String message = error.getDefaultMessage();
        return message != null ? message : DEFAULT_VALIDATION_MESSAGE;
    }
}