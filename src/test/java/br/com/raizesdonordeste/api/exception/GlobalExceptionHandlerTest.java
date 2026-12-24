package br.com.raizesdonordeste.api.exception;

import br.com.raizesdonordeste.domain.exception.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.*;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-24T12:00:00Z"), ZoneOffset.UTC);

    public enum DummyEnum { OPCAO_A, OPCAO_B }

    public record DummyDTO(
            @NotNull(message = "Opção é obrigatória") DummyEnum opcao,
            @NotNull(message = "Quantidade é obrigatória") @Min(value = 1, message = "Mínimo 1") Integer quantidade
    ) {}

    @RestController
    static class TestController {
        @PostMapping("/test/dto")
        public String testDto(@Valid @RequestBody DummyDTO dto) { return "OK"; }

        @GetMapping("/test/404")
        public void testNotFound() { throw new ResourceNotFoundException("Recurso não encontrado"); }

        @GetMapping("/test/409-stock")
        public void testStock() { throw new InsufficientStockException("Estoque insuficiente"); }

        @GetMapping("/test/409-status")
        public void testStatus() { throw new InvalidStatusTransitionException("Transição inválida"); }

        @GetMapping("/test/403-operation")
        public void testOperation() { throw new OperationNotAllowedException("Operação não permitida"); }

        @GetMapping("/test/403-access-denied")
        public void testAccessDenied() { throw new AccessDeniedException("Acesso negado"); }

        @GetMapping("/test/401")
        public void testUnauthorized() { throw new InvalidCredentialsException(); }

        @GetMapping("/test/500")
        public void testInternalError() { throw new RuntimeException("Segredo interno do banco"); }
    }

    @BeforeEach
    void setUp() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler(clock);
        mockMvc = MockMvcBuilders.standaloneSetup(new TestController()).setControllerAdvice(handler).build();
        MDC.put("requestId", "req-test-123");
    }

    @AfterEach
    void tearDown() { MDC.clear(); }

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
    @DisplayName("Deve retornar 422 VALIDACAO_FALHOU quando campo obrigatório estivar ausente")
    void shouldReturn422ForMissingRequiredField() throws Exception {
        mockMvc.perform(post("/test/dto")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantidade\": 5}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("VALIDACAO_FALHOU"))
                .andExpect(jsonPath("$.details[0].field").value("opcao"));
    }

    @Test
    @DisplayName("Deve retornar 404 RECURSO_NAO_ENCONTRADO")
    void shouldReturn404() throws Exception {
        mockMvc.perform(get("/test/404"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("RECURSO_NAO_ENCONTRADO"))
                .andExpect(jsonPath("$.requestId").value("req-test-123"));
    }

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
    @DisplayName("Deve retornar 403 Forbidden para OperationNotAllowedException e AccessDeniedException")
    void shouldReturn403ForForbiddenExceptions() throws Exception {
        mockMvc.perform(get("/test/403-operation"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("OPERACAO_NAO_PERMITIDA"));

        mockMvc.perform(get("/test/403-access-denied"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("ACESSO_NEGADO"));
    }

    @Test
    @DisplayName("Deve retornar 401 Unauthorized para InvalidCredentialsException")
    void shouldReturn401() throws Exception {
        mockMvc.perform(get("/test/401"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("CREDENCIAIS_INVALIDAS"));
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
