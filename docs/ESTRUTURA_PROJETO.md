# Estrutura do projeto: Raízes do Nordeste API

Guia de consulta para o desenvolvimento. Mostra onde cada coisa mora, o que entra em cada pasta e o que **não** deve entrar.

- Stack: Java 21, Spring Boot 4.2.1, Maven, Spring Data JPA, Spring Security + JWT, PostgreSQL, Flyway, springdoc (OpenAPI), configuração em YAML.
- Pacote base: `br.com.raizesdonordeste`
- Arquitetura em camadas: `api`, `application`, `domain`, `infrastructure`.
- Convenção de idioma (D14): classes, métodos, atributos, DTOs e exceções em **inglês**; tabelas, colunas, enums, campos JSON e códigos de erro em **português**; commits e documentação em **português** (Conventional Commits).

---

## 1. Raiz do repositório

A raiz do Git é a raiz do projeto Maven (nada de pasta aninhada).

```
raizes-do-nordeste-api/
├── .git/
├── .mvn/                    (wrapper do Maven, versionado)
├── mvnw
├── mvnw.cmd
├── pom.xml
├── README.md
├── .gitignore
├── .env.example
├── docker-compose.yml
├── docs/
├── postman/
└── src/
```

| Item | Para que serve |
|---|---|
| `.mvn/`, `mvnw`, `mvnw.cmd` | Maven Wrapper. Permite rodar `./mvnw` sem ter o Maven instalado. Versionar sempre. No Windows, marcar `mvnw` como executável no Git (`git update-index --chmod=+x mvnw`). |
| `pom.xml` | Dependências e plugins. Versões de JJWT e springdoc ficam em `<properties>`. |
| `README.md` | Guia de execução para o corretor: requisitos, `.env`, subir o banco, rodar a API, Swagger, rodar a coleção Postman, usuários de seed. |
| `.gitignore` | Já ignora `.env`, `target/`, IDEs, logs. Se quiser, inclua este arquivo de estrutura aqui. |
| `.env.example` | Modelo das variáveis de ambiente. Sem aspas, sem espaços ao redor do `=`, sem `$` nos valores. O `.env` real é local e **nunca** vai para o Git. |
| `docker-compose.yml` | Sobe o PostgreSQL (healthcheck, volume `pgdata`, `TZ=UTC`). Lê o `.env` da mesma pasta. |
| `docs/` | Documentação (seção 2). |
| `postman/` | Coleção e ambiente do Postman (seção 3). |
| `src/` | Código e recursos (seções 4 a 6). |
| `target/` | Gerada pelo Maven. Ignorada pelo Git. |

---

## 2. `docs/`

```
docs/
├── requisitos.md
├── decisoes.md
├── dicionario-de-dados.md
├── contratos-api.md
├── lgpd.md
├── rastreabilidade.md
├── openapi.yaml
└── diagramas/
    ├── casos-de-uso.drawio
    ├── der.drawio
    └── classes-dominio.drawio
```

| Arquivo | Conteúdo |
|---|---|
| `requisitos.md` | RFs, RNFs, regras de negócio (RN-01 a RN-18), máquina de estados, multicanalidade, ambiguidades e premissas, quadro Implementado × Proposto. |
| `decisoes.md` | As 15 decisões de arquitetura (D1 a D15) com opções, escolha e justificativa. Alterações de stack (Java 21, Boot 4) entram aqui. |
| `dicionario-de-dados.md` | Esquema físico do banco: tabelas, colunas, tipos, constraints, índices. É a especificação das migrations Flyway. |
| `contratos-api.md` | Contrato de cada endpoint no template do roteiro (finalidade, método/rota, perfis, parâmetros, request, response, status codes, erro). Escrever junto com cada endpoint. |
| `lgpd.md` | Mapa de dados pessoais: finalidade, base legal, retenção, consentimento, direitos do titular. |
| `rastreabilidade.md` | Matriz requisito → caso de uso → endpoint → tabela → teste → status. |
| `openapi.yaml` | Exportado do springdoc no fim, para o corretor ver o contrato sem subir a aplicação. |
| `diagramas/` | Fontes `.drawio` (casos de uso em 4 páginas, DER, classes em 2 páginas). Se quiser, exporte também PDF/PNG para o documento final. |

---

## 3. `postman/`

```
postman/
├── raizes-do-nordeste.postman_collection.json
└── raizes-do-nordeste.postman_environment.json
```

- A coleção é a **evidência executável** do plano de testes (T01 em diante).
- Pastas dentro da coleção: `Auth`, `Usuarios`, `Unidades`, `Produtos`, `Estoque`, `Pedidos`, `Pagamentos`, `Fidelidade`, `Auditoria`, `Erros`.
- O ambiente guarda `baseUrl` e `token`. O script do login salva o token: `pm.environment.set("token", pm.response.json().accessToken)`.
- Exporte novamente e commite a cada endpoint novo.

---

## 4. `src/main/java/br/com/raizesdonordeste/`

```
br/com/raizesdonordeste/
├── RaizesDoNordesteApplication.java
├── api/
│   ├── controller/
│   ├── dto/
│   │   ├── request/
│   │   └── response/
│   ├── mapper/
│   └── exception/
├── application/
│   ├── service/
│   ├── command/
│   ├── port/
│   └── security/
├── domain/
│   ├── entity/
│   ├── enums/
│   ├── exception/
│   └── repository/
└── infrastructure/
    ├── config/
    ├── persistence/
    ├── payment/
    ├── security/
    ├── logging/
    └── scheduling/
```

### `RaizesDoNordesteApplication.java`
Classe com `@SpringBootApplication`. **Precisa ficar no pacote base**, para o Spring encontrar tudo nos subpacotes.

### Camada `api` (interface HTTP)
Recebe a requisição, valida o formato, chama a aplicação e devolve JSON. **Sem regra de negócio.**

| Pacote | Conteúdo | Exemplos |
|---|---|---|
| `api.controller` | Endpoints REST, `@PreAuthorize` por perfil, anotações OpenAPI (`@Operation`, `@ApiResponse`). Finos: delegam ao service. | `AuthController`, `UserController`, `UnitController`, `ProductController`, `StockController`, `OrderController`, `PaymentController`, `LoyaltyController`, `AuditController` |
| `api.dto.request` | Entradas com Bean Validation (`@NotNull`, `@NotBlank`, `@Email`, `@Size`, `@Min`, `@Valid`). Campos conforme a decisão sobre nomes (D14 e a escolha A/B de erros). | `LoginRequest`, `CreateUserRequest`, `CreateOrderRequest`, `CreateOrderItemRequest`, `ProcessPaymentRequest`, `StockMovementRequest`, `UpdateStatusRequest` |
| `api.dto.response` | Saídas. **Nunca** expõem hash de senha ou token interno. | `LoginResponse`, `UserResponse`, `OrderResponse`, `PaymentResponse`, `LoyaltyBalanceResponse`, `PagedResponseDTO<T>` |
| `api.mapper` | Conversão entre DTO e entidade/comando (e tradução português ↔ inglês). | `OrderMapper`, `UserMapper` |
| `api.exception` | Tradução de exceções para o JSON de erro padrão. | `GlobalExceptionHandler`, `ErrorResponse`, `ErrorDetail` |

### Camada `application` (casos de uso)
Orquestra o fluxo: transações, chamadas a repositórios, regras que envolvem várias entidades, auditoria.

| Pacote | Conteúdo | Exemplos |
|---|---|---|
| `application.service` | Serviços com `@Service` e `@Transactional`. | `AuthService`, `UserService`, `CatalogService`, `StockService`, `OrderService`, `PaymentService`, `LoyaltyService`, `ConsentService`, `AuditService` |
| `application.command` | Objetos de entrada dos casos de uso, independentes de HTTP. | `CreateOrderCommand`, `ProcessPaymentCommand` |
| `application.port` | **Interfaces** para o mundo externo, implementadas na infraestrutura. | `PaymentGateway`, `PaymentRequest`, `PaymentResult`, `TokenProvider` |
| `application.security` | Tipos de segurança usados pelos serviços (ficam aqui porque a application não pode depender da infrastructure). | `AuthenticatedUser` (id, perfil, unidade), `UnitAccessPolicy` |

### Camada `domain` (núcleo)
Entidades e regras invariantes. Não conhece HTTP nem a camada de infraestrutura.

| Pacote | Conteúdo | Exemplos |
|---|---|---|
| `domain.entity` | Entidades JPA com comportamento (D13: anotações JPA direto na entidade). Sem setters públicos, sem `@Data`. | `Unit`, `User`, `Product`, `UnitStock`, `StockMovement`, `Order`, `OrderItem`, `Payment`, `Loyalty`, `LoyaltyTransaction`, `Consent`, `AuditLog` |
| `domain.enums` | Enumerações persistidas com `@Enumerated(EnumType.STRING)`. Valores em português. | `UserRole`, `OrderChannel`, `OrderStatus`, `PaymentStatus`, `ConsentStatus`, `StockMovementType`, `LoyaltyTransactionType` |
| `domain.exception` | Violações de regra de negócio, sem conhecer HTTP. Carregam um código de erro em português. | `DomainException`, `ResourceNotFoundException`, `InsufficientStockException`, `InvalidStatusTransitionException`, `ConsentRequiredException`, `BusinessRuleException` |
| `domain.repository` | Interfaces Spring Data JPA (D12: direto no domínio). Queries de baixa atômica de estoque e updates condicionais de status. | `UserRepository`, `UnitRepository`, `ProductRepository`, `UnitStockRepository`, `OrderRepository`, `PaymentRepository`, `StockMovementRepository`, `LoyaltyRepository`, `ConsentRepository`, `AuditLogRepository` |

Pasta opcional `domain.service`: **não criar** até existir uma regra que não caiba em nenhuma entidade.

### Camada `infrastructure` (detalhes técnicos)
Implementa portas e configura frameworks.

| Pacote | Conteúdo | Exemplos |
|---|---|---|
| `infrastructure.config` | Configurações gerais e beans. | `OpenApiConfig` (esquema `bearerAuth`), bean `Clock`, classe de propriedades `app.*` |
| `infrastructure.persistence` | Apenas o que for específico de consulta, como `Specification` dos filtros. | `OrderSpecifications` (canal, status, unidade, cliente) |
| `infrastructure.payment` | Gateway simulado (implementa `PaymentGateway`). Resultados: aprovado, recusado, falha. | `MockPaymentGateway`, `GatewayUnavailableException` |
| `infrastructure.security` | Tudo de Spring Security e JWT. | `SecurityConfig`, `JwtTokenProvider`, `JwtAuthenticationFilter`, `RestAuthenticationEntryPoint` (401), `RestAccessDeniedHandler` (403) |
| `infrastructure.logging` | Rastreabilidade técnica. | `RequestIdFilter` (`requestId` no `MDC`, no log e no JSON de erro) |
| `infrastructure.scheduling` | Jobs agendados (`@Scheduled`, com `@EnableScheduling`). Só chama um service da application. | `OrderExpirationJob` |

### Regra de dependência entre camadas
```
api  ─────────►  application  ─────────►  domain
                      ▲
infrastructure  ──────┘   (implementa as portas; também usa domain)
```

- `api` usa `application` e `domain`; **nunca** `infrastructure`.
- `application` usa `domain`; **nunca** `api` nem `infrastructure` (fala com o mundo externo pelas portas).
- `domain` não depende de nenhuma outra camada. Concessões declaradas: anotações JPA (D13) e Spring Data nos repositórios (D12).
- `infrastructure` implementa as portas e carrega os detalhes de framework.

---

## 5. `src/main/resources/`

```
resources/
├── application.yml
├── application-dev.yml
├── application-test.yml
└── db/
    ├── migration/
    └── seed/
```

| Item | Conteúdo |
|---|---|
| `application.yml` | Configuração base: datasource, JPA (`ddl-auto: validate`, `open-in-view: false`, `jdbc.time_zone: UTC`), Flyway, Jackson, springdoc, actuator, bloco `app.*` (JWT, simulação de pagamento, prazo de expiração, pontos por real). `spring.config.import: optional:file:.env[.properties]` para ler o `.env`. |
| `application-dev.yml` | Perfil de desenvolvimento. Adiciona `classpath:db/seed` às `flyway.locations`. |
| `application-test.yml` | Perfil de testes, apontando para outro banco (ou Testcontainers no futuro). |
| `db/migration/` | Migrations de schema e dados essenciais (ver abaixo). |
| `db/seed/` | Dados de demonstração (usuários por perfil, unidades, produtos, estoque). Só roda no perfil `dev`. |

**Migrations planejadas (`db/migration/`):**

| Arquivo | Conteúdo |
|---|---|
| `V1__criar_acesso.sql` | `unidades`, `usuarios` |
| `V2__criar_catalogo_estoque.sql` | `produtos`, `estoque_unidades` |
| `V3__criar_pedidos.sql` | `pedidos`, `itens_pedido` |
| `V4__criar_movimentacoes_estoque.sql` | `movimentacoes_estoque` |
| `V5__criar_pagamentos.sql` | `pagamentos` + índice único parcial de pagamento aprovado |
| `V6__criar_fidelidade_lgpd.sql` | `consentimentos`, `fidelidades`, `fidelidade_movimentacoes` |
| `V7__criar_auditoria.sql` | `auditoria` |
| `V8__criar_indices.sql` | índices de FK e de filtros |
| `V9__dados_essenciais.sql` | cliente genérico de sistema (obrigatório, não é demonstração) |

Seed: `db/seed/V100__seed_demonstracao.sql`.

Regras de migration:
- Nunca editar uma migration já aplicada. Em desenvolvimento local, `docker compose down -v` e subir de novo.
- Nomes de constraint iguais aos do dicionário de dados (`uq_...`, `ck_...`).
- O hash BCrypt dos usuários de seed contém `$` (ok em SQL; não pode ir em `.env`).

---

## 6. `src/test/java/br/com/raizesdonordeste/`

```
test/java/br/com/raizesdonordeste/
├── domain/
├── application/
└── api/
```

| Pacote | O que testar |
|---|---|
| `domain` | JUnit puro, sem Spring: transições de `OrderStatus`, `Order.calculateTotal`, `Product.discountFor`, `Loyalty.pointsFor`, `Consent.revoke`. |
| `application` | Serviços (com mocks ou banco de teste): criação de pedido, estoque insuficiente, pagamento aprovado/recusado/falha. |
| `api` | Contrato dos controllers: status codes, JSON de erro padrão, 401/403, 400 × 422. |

A coleção Postman continua sendo a evidência principal. Os testes JUnit são complemento.

---

## 7. Onde eu coloco...? (consulta rápida)

| Preciso criar... | Vai em... |
|---|---|
| Um endpoint novo | `api.controller` + DTOs em `api.dto.*` + método no `application.service` |
| Uma validação de formato (`@NotNull`, `@Email`) | DTO em `api.dto.request` |
| Uma regra de negócio de uma entidade (calcular total, validar transição) | método na entidade em `domain.entity` |
| Uma regra que envolve várias entidades ou transação | `application.service` |
| Uma consulta ao banco | método em `domain.repository` (filtros dinâmicos em `infrastructure.persistence`) |
| Baixa de estoque atômica | `@Modifying @Query` em `UnitStockRepository` |
| Uma exceção de negócio | `domain.exception` |
| O mapeamento exceção → HTTP | `api.exception.GlobalExceptionHandler` |
| Uma integração externa (pagamento) | interface em `application.port`, implementação em `infrastructure.*` |
| Um filtro HTTP (JWT, requestId) | `infrastructure.security` / `infrastructure.logging` |
| Uma configuração técnica (bean `Clock`, OpenAPI) | `infrastructure.config` |
| Um job agendado | `infrastructure.scheduling` |
| Um valor configurável (prazo de 30 min, pontos por real) | `application.yml` em `app.*` |
| Uma tabela ou coluna nova | nova migration `V{n}__...` + atualizar dicionário e DER |
| Uma decisão que mudou | `docs/decisoes.md` |
| Um contrato novo de endpoint | `docs/contratos-api.md` |

---

## 8. Convenções de nomes

- Pacotes: minúsculas, sem acento (`api.controller`).
- Classes: `PascalCase`, em inglês (`OrderService`). Sufixos: `Controller`, `Service`, `Repository`, `Request`, `Response`, `Command`, `Mapper`, `Exception`, `Config`, `Filter`.
- Enums: classe em inglês, valores em português maiúsculos (`OrderStatus.AGUARDANDO_PAGAMENTO`).
- Tabelas e colunas: português, `snake_case`, plural nas tabelas (`pedidos`, `canal_pedido`).
- JSON: português, `camelCase` (`canalPedido`, `valorTotal`).
- Códigos de erro: português, `SNAKE_CASE_MAIUSCULO` (`ESTOQUE_INSUFICIENTE`).
- Migrations: `V{n}__descricao_em_portugues.sql`.
- Commits (Conventional Commits em português): `feat:`, `fix:`, `refactor:`, `docs:`, `chore:`, `test:`.

---

## 9. Git e pastas vazias

- O Git não versiona pasta vazia. Nas pastas ainda sem classe, use um arquivo `.gitkeep` e apague-o quando a primeira classe entrar.
- Commits iniciais sugeridos:
  1. `chore: gera projeto Spring Boot`
  2. `chore: cria estrutura de pacotes`
