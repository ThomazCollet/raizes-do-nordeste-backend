package br.com.raizesdonordeste.api.exception;

import br.com.raizesdonordeste.domain.exception.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.*;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-24T12:00:00Z"), ZoneOffset.UTC);

    public enum DummyEnum {
        OPCAO_A, OPCAO_B
    }

    public record DummyDTO(
            @NotNull(message = "Opção é obrigatória") DummyEnum opcao,
            @NotNull(message = "Quantidade é obrigatória") @Min(value = 1, message = "Mínimo 1") Integer quantidade) {
    }

    public record ItemDTO(
            @NotNull(message = "Quantidade é obrigatória") @Min(value = 1, message = "Mínimo 1") Integer quantidade) {
    }

    public record NestedDTO(
            @NotEmpty(message = "Itens são obrigatórios") @Valid List<ItemDTO> itens) {
    }

    @RestController
    static class TestController {
        @PostMapping("/test/dto")
        public String testDto(@Valid @RequestBody DummyDTO dto) {
            return "OK";
        }

        @PostMapping("/test/nested")
        public String testNested(@Valid @RequestBody NestedDTO dto) {
            return "OK";
        }

        @GetMapping("/test/required-param")
        public String testRequiredParam(@RequestParam Integer n) {
            return "OK";
        }

        @GetMapping("/test/constrained-param")
        public String testConstrainedParam(@RequestParam @Min(value = 1, message = "Mínimo 1") Integer n) {
            return "OK";
        }

        @GetMapping("/test/request-validation")
        public void testRequestValidation() {
            throw new RequestValidationException("page", "O número da página deve ser maior ou igual a 1.");
        }

        @GetMapping("/test/404")
        public void testNotFound() {
            throw new ResourceNotFoundException("Recurso não encontrado");
        }

        @GetMapping("/test/409-stock")
        public void testStock() {
            throw new InsufficientStockException("Estoque insuficiente");
        }

        @GetMapping("/test/409-status")
        public void testStatus() {
            throw new InvalidStatusTransitionException("Transição inválida");
        }

        @GetMapping("/test/409-conflict")
        public void testConflict() {
            throw new ResourceConflictException("EMAIL_JA_CADASTRADO", "E-mail já cadastrado.");
        }

        @GetMapping("/test/409-integrity")
        public void testIntegrity() {
            throw new DataIntegrityViolationException(
                    "duplicate key value violates unique constraint \"uq_usuarios_email\"");
        }

        @GetMapping("/test/422-business")
        public void testBusinessRule() {
            throw new BusinessRuleException("Regra violada");
        }

        @GetMapping("/test/403-operation")
        public void testOperation() {
            throw new OperationNotAllowedException("Operação não permitida");
        }

        @GetMapping("/test/403-consent")
        public void testConsent() {
            throw new ConsentRequiredException("Consentimento obrigatório");
        }

        @GetMapping("/test/403-access-denied")
        public void testAccessDenied() {
            throw new AccessDeniedException("Acesso negado");
        }

        @GetMapping("/test/401")
        public void testUnauthorized() {
            throw new InvalidCredentialsException();
        }

        @GetMapping("/test/401-authentication")
        public void testAuthentication() {
            throw new BadCredentialsException("token inválido");
        }

        @GetMapping("/test/500")
        public void testInternalError() {
            throw new RuntimeException("Segredo interno do banco");
        }
    }

    @BeforeEach
    void setUp() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler(clock);
        mockMvc = MockMvcBuilders.standaloneSetup(new TestController()).setControllerAdvice(handler).build();
        MDC.put("requestId", "req-test-123");
    }

    @AfterEach
    void tearDown() {
        MDC.clear();
    }

    // ---------------- 400 x 422 (corpo da requisição) ----------------

    @Test
    @DisplayName("Deve retornar 400 JSON_MALFORMADO para sintaxe JSON inválida")
    void shouldReturn400ForMalformedJson() throws Exception {
        mockMvc.perform(post("/test/dto")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{ opcao: "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("JSON_MALFORMADO"))
                .andExpect(jsonPath("$.timestamp").value("2026-12-24T12:00:00Z"))
                .andExpect(jsonPath("$.path").value("/test/dto"))
                .andExpect(jsonPath("$.requestId").value("req-test-123"));
    }

    @Test
    @DisplayName("Deve retornar 400 JSON_MALFORMADO para corpo ausente")
    void shouldReturn400ForMissingBody() throws Exception {
        mockMvc.perform(post("/test/dto").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("JSON_MALFORMADO"));
    }

    @Test
    @DisplayName("Deve retornar 400 (e não 422) para erro de sintaxe em objeto aninhado")
    void shouldReturn400ForSyntaxErrorInsideNestedObject() throws Exception {
        mockMvc.perform(post("/test/nested")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"itens\":[{\"quantidade\": abc}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("JSON_MALFORMADO"));
    }

    @Test
    @DisplayName("Deve retornar 422 VALIDACAO_FALHOU para enum inválido no DTO")
    void shouldReturn422ForInvalidEnum() throws Exception {
        mockMvc.perform(post("/test/dto")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"opcao\": \"INVALIDA\", \"quantidade\": 5}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("VALIDACAO_FALHOU"))
                .andExpect(jsonPath("$.details[0].field").value("opcao"));
    }

    @Test
    @DisplayName("Deve retornar 422 com o caminho completo do campo para tipo errado em item aninhado")
    void shouldReturn422WithFullPathForWrongTypeInNestedItem() throws Exception {
        mockMvc.perform(post("/test/nested")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"itens\":[{\"quantidade\":\"abc\"}]}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("VALIDACAO_FALHOU"))
                .andExpect(jsonPath("$.details[0].field").value("itens[0].quantidade"));
    }

    @Test
    @DisplayName("Deve retornar 422 VALIDACAO_FALHOU quando campo obrigatório estiver ausente")
    void shouldReturn422ForMissingRequiredField() throws Exception {
        mockMvc.perform(post("/test/dto")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"quantidade\": 5}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("VALIDACAO_FALHOU"))
                .andExpect(jsonPath("$.details[0].field").value("opcao"));
    }

    @Test
    @DisplayName("Deve retornar 422 com o caminho completo do campo para violação de Bean Validation em item aninhado")
    void shouldReturn422WithFullPathForBeanValidationInNestedItem() throws Exception {
        mockMvc.perform(post("/test/nested")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"itens\":[{\"quantidade\":0}]}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.details[0].field").value("itens[0].quantidade"))
                .andExpect(jsonPath("$.details[0].message").value("Mínimo 1"));
    }

    // ---------------- 422 (parâmetros) ----------------

    @Test
    @DisplayName("Deve retornar 422 para RequestValidationException (paginação inválida)")
    void shouldReturn422ForRequestValidationException() throws Exception {
        mockMvc.perform(get("/test/request-validation"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("VALIDACAO_FALHOU"))
                .andExpect(jsonPath("$.details[0].field").value("page"))
                .andExpect(jsonPath("$.requestId").value("req-test-123"));
    }

    @Test
    @DisplayName("Deve retornar 422 quando parâmetro obrigatório da query estiver ausente")
    void shouldReturn422ForMissingRequestParameter() throws Exception {
        mockMvc.perform(get("/test/required-param"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("VALIDACAO_FALHOU"))
                .andExpect(jsonPath("$.details[0].field").value("n"));
    }

    @Test
    @DisplayName("Deve retornar 422 quando parâmetro da query tiver tipo inválido")
    void shouldReturn422ForParameterTypeMismatch() throws Exception {
        mockMvc.perform(get("/test/required-param").param("n", "abc"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("VALIDACAO_FALHOU"))
                .andExpect(jsonPath("$.details[0].field").value("n"));
    }

    @Test
    @DisplayName("Deve retornar 422 para constraint declarada direto no parâmetro (validação de método)")
    void shouldReturn422ForConstraintOnRequestParameter() throws Exception {
        mockMvc.perform(get("/test/constrained-param").param("n", "0"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("VALIDACAO_FALHOU"))
                .andExpect(jsonPath("$.details[0].field").value("n"))
                .andExpect(jsonPath("$.details[0].message").value("Mínimo 1"));
    }

    // ---------------- 404 / 405 / 415 ----------------

    @Test
    @DisplayName("Deve retornar 404 RECURSO_NAO_ENCONTRADO")
    void shouldReturn404() throws Exception {
        mockMvc.perform(get("/test/404"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("RECURSO_NAO_ENCONTRADO"))
                .andExpect(jsonPath("$.requestId").value("req-test-123"));
    }

    @Test
    @DisplayName("Deve retornar 405 METODO_NAO_PERMITIDO para método HTTP não suportado")
    void shouldReturn405() throws Exception {
        mockMvc.perform(post("/test/404"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.error").value("METODO_NAO_PERMITIDO"));
    }

    @Test
    @DisplayName("Deve retornar 415 MEDIA_TYPE_NAO_SUPORTADO (e não 500) para Content-Type não suportado")
    void shouldReturn415ForUnsupportedMediaType() throws Exception {
        mockMvc.perform(post("/test/dto")
                .contentType(MediaType.TEXT_PLAIN)
                .content("qualquer coisa"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.error").value("MEDIA_TYPE_NAO_SUPORTADO"));
    }

    // ---------------- 409 ----------------

    @Test
    @DisplayName("Deve retornar 409 Conflict para estoque insuficiente e transição inválida")
    void shouldReturn409ForConflictExceptions() throws Exception {
        mockMvc.perform(get("/test/409-stock"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("ESTOQUE_INSUFICIENTE"));

        mockMvc.perform(get("/test/409-status"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("TRANSICAO_STATUS_INVALIDA"));
    }

    @Test
    @DisplayName("Deve retornar 409 com o código informado em ResourceConflictException")
    void shouldReturn409WithCustomCodeForResourceConflict() throws Exception {
        mockMvc.perform(get("/test/409-conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("EMAIL_JA_CADASTRADO"));
    }

    @Test
    @DisplayName("Deve retornar 409 CONFLITO_DE_DADOS para violação de integridade sem vazar SQL")
    void shouldReturn409ForDataIntegrityViolationWithoutLeakingSql() throws Exception {
        mockMvc.perform(get("/test/409-integrity"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("CONFLITO_DE_DADOS"))
                .andExpect(jsonPath("$.message").value(not(containsString("uq_usuarios_email"))))
                .andExpect(jsonPath("$.details", hasSize(0)));
    }

    // ---------------- 422 (regra de negócio) / 403 / 401 / 500 ----------------

    @Test
    @DisplayName("Deve retornar 422 REGRA_NEGOCIO_VIOLADA para BusinessRuleException")
    void shouldReturn422ForBusinessRule() throws Exception {
        mockMvc.perform(get("/test/422-business"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("REGRA_NEGOCIO_VIOLADA"));
    }

    @Test
    @DisplayName("Deve retornar 403 Forbidden para OperationNotAllowedException, ConsentRequiredException e AccessDeniedException")
    void shouldReturn403ForForbiddenExceptions() throws Exception {
        mockMvc.perform(get("/test/403-operation"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("OPERACAO_NAO_PERMITIDA"));

        mockMvc.perform(get("/test/403-consent"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("CONSENTIMENTO_OBRIGATORIO"));

        mockMvc.perform(get("/test/403-access-denied"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("ACESSO_NEGADO"));
    }

    @Test
    @DisplayName("Deve retornar 401 para InvalidCredentialsException e para AuthenticationException")
    void shouldReturn401() throws Exception {
        mockMvc.perform(get("/test/401"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("CREDENCIAIS_INVALIDAS"));

        mockMvc.perform(get("/test/401-authentication"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("NAO_AUTENTICADO"));
    }

    @Test
    @DisplayName("Deve retornar 500 ERRO_INTERNO sem vazar mensagem original")
    void shouldReturn500WithoutLeakingDetails() throws Exception {
        mockMvc.perform(get("/test/500"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error").value("ERRO_INTERNO"))
                .andExpect(jsonPath("$.message").value(not(containsString("Segredo interno do banco"))));
    }
}