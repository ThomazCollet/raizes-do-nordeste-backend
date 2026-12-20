# Registro de Decisões - Projeto Raízes do Nordeste (Back-End)

**Local no repositório:** `/docs/decisoes.md`

**Aluno:** Thomaz de Aquino Collet e Silva - RU: 5107245 

**Última atualização:** 19/12/2026

---

## Quadro-resumo

| #    | Decisão                          | Bloco | Status     | Escolha em uma linha                                                                                           |
| :--- | :------------------------------- | :---- | :--------- | :------------------------------------------------------------------------------------------------------------- |
| 1    | Fluxo de pagamento               | A     | ☑ decidido | Separação em duas etapas (POST /pedidos e POST /pagamentos/processar) com pedido AGUARDANDO_PAGAMENTO          |
| 2    | Máquina de estados do pedido     | A     | ☑ decidido | Ciclo rigoroso com regras de transição estritas por perfil (RBAC) e expiração automática por timeout           |
| 3    | Baixa de estoque e concorrência  | A     | ☑ decidido | Baixa imediata na criação via update condicional e devolução de estoque por cancelamento ou expiração          |
| 6    | Tentativas de pagamento          | A     | ☑ decidido | Múltiplas tentativas por pedido (relação 1:N), distinguindo recusa de negócio de falha técnica                 |
| 4    | Cliente anônimo (totem/balcão)   | B     | ☑ decidido | Cliente genérico de sistema para preservar NOT NULL e totem autenticado via JWT de serviço por unidade         |
| 5    | Escopo por unidade               | B     | ☑ decidido | Coluna unidade_id anulável na tabela de usuários para isolamento lógico por unidade nas filiais                |
| 8    | Códigos de validação (400 × 422) | C     | ☑ decidido | HTTP 400 estrito para JSON malformado/ilegível e HTTP 422 para dados válidos mas incorretos/regras violadas    |
| 9    | Paginação                        | C     | ☑ decidido | Paginação em base 1 exposta ao cliente, convertida para base 0 no Spring, com DTO enxuto e teto de 50 itens    |
| 10   | Auditoria                        | C     | ☑ decidido | Gravação síncrona transacional de operações sensíveis, restrita por unidade para gerência e global para matriz |
| 11   | Idempotency-Key                  | C     | ☑ decidido | Documentado como Proposto para manter o MVP acadêmico enxuto                                                   |
| 12   | Repositórios                     | D     | ☑ decidido | Interfaces do Spring Data JPA injetadas diretamente no domínio como concessão arquitetural pragmática          |
| 13   | Entidades JPA                    | D     | ☑ decidido | Anotações JPA aplicadas diretamente nas classes de domínio para evitar duplicação e mappers                    |
| 14   | Idioma do código                 | D     | ☑ decidido | DTOs de borda (JSON) em português; domínio/entidades/exceções em inglês; banco e commits em português          |
| 15   | JWT                              | D     | ☑ decidido | Stateless JWT (HS256) com expiração de 2 horas para todos os perfis e segredo via variável de ambiente         |
| 7    | Fidelidade e consentimento       | E     | ☑ decidido | Acúmulo de pontos na entrega (`ENTREGUE`) com consentimento obrigatório e congelamento de saldo em revogação   |

_Status: ☐ pendente → ◐ em análise → ☑ decidido._

---

## Perguntas de verificação

1. E se o gateway de pagamento cair ou demorar?
2. E se dois clientes pedirem o último item ao mesmo tempo?
3. Consigo escrever um teste (Postman) que prove essa regra?
4. Consigo explicar essa escolha em uma entrevista técnica?

---

## BLOCO A - Pagamento, estados e estoque

### Decisão 1 - Fluxo de pagamento

**Pergunta:** o pagamento acontece dentro da criação do pedido ou em uma chamada separada?

**Opções consideradas:**
- A) Dentro do `POST /pedidos` (uma chamada). Mais simples; acopla pedido e gateway, dificulta retentativa.
- B) Pedido criado como `AGUARDANDO_PAGAMENTO` e pagamento em `POST /pagamentos/processar`. Desacopla, permite retentativa; custo: duas chamadas.

**Decisão tomada:** Opção B - Criação do pedido em estado AGUARDANDO_PAGAMENTO (POST /pedidos) e processamento do pagamento em chamada separada (POST /pagamentos/processar).

**Justificativa:** Escolhi separar as etapas para evitar o acoplamento direto entre a criação do pedido e o gateway externo, permitindo que o cliente tente pagar novamente caso ocorra falha técnica ou recusa, abrindo mão da simplicidade de uma chamada única.

**Impacto (DER / endpoints / testes):** Criação de dois endpoints distintos (POST /pedidos e POST /pagamentos/processar), adição do status inicial AGUARDANDO_PAGAMENTO no ciclo de vida do pedido e necessidade de testar o fluxo encadeado na coleção do Postman (cenários T04 e T05).

---

### Decisão 2 - Máquina de estados do pedido

**Pergunta:** quais status existem, quais transições são válidas e **quem** executa cada uma?

**Pontos decididos:**
- `PAGO` e `COZINHA` são estados separados ou a aprovação já leva à cozinha?
- Quem pode cancelar, e até qual estado?
- Quais estados são finais?

**Decisão tomada:** Ciclo rigoroso de `AGUARDANDO_PAGAMENTO` até `ENTREGUE`, com estados finais bem definidos (`ENTREGUE`, `CANCELADO`, `PAGAMENTO_RECUSADO`) e transições restritas por perfil (RBAC).

| De                   | Para               | Quem executa                          | Condição / efeito                                                |
| :------------------- | :----------------- | :------------------------------------ | :--------------------------------------------------------------- |
| AGUARDANDO_PAGAMENTO | PAGO               | Sistema                               | Pagamento aprovado pelo gateway                                  |
| AGUARDANDO_PAGAMENTO | PAGAMENTO_RECUSADO | Sistema                               | Pagamento recusado; estoque é devolvido (Estado Final)           |
| AGUARDANDO_PAGAMENTO | CANCELADO          | Cliente / Atendente / Gerente / Admin | Cancelado antes do pagamento; estoque é devolvido                |
| AGUARDANDO_PAGAMENTO | CANCELADO          | Sistema                               | Expiração automática por timeout (30 min); estoque devolvido     |
| PAGO                 | CANCELADO          | Gerente / Admin                       | Cancelamento administrativo pós-pagamento; estoque devolvido     |
| PAGO                 | COZINHA            | Cozinha                               | Início do preparo dos itens na unidade                           |
| COZINHA              | CANCELADO          | Gerente / Admin                       | Cancelamento administrativo durante o preparo; estoque devolvido |
| COZINHA              | PRONTO             | Cozinha                               | Preparo concluído, pronto para entrega/retirada                  |
| PRONTO               | ENTREGUE           | Atendente                             | Pedido entregue ao cliente no balcão ou retirada (Estado Final)  |

**Transição inválida retorna:** 409 Conflict (com a exceção `InvalidStatusTransitionException`). 

**Justificativa:** Adotar uma máquina de estados rígida com transições restritas impede fluxos incorretos e centraliza o cancelamento pós-pagamento nos perfis gerenciais e matriz.

**Impacto (enum de status, endpoint de status, testes de 409/403):** Atualização do Enum de status no domínio, restrições de segurança por perfil (RBAC) no endpoint de atualização de status, e cobertura de testes para transições ilegais retornando 409 e acessos não autorizados retornando 403.

---

### Decisão 3 - Baixa de estoque e concorrência

**Pergunta:** em que momento o estoque é baixado e como evitar que dois pedidos usem o mesmo saldo?

**Opções consideradas - momento da baixa:**
- A) Na criação do pedido: evita vender o mesmo item duas vezes; segura estoque de pedido não pago (exige expiração e devolução).
- B) Após pagamento aprovado: sem estoque preso; permite dois pedidos pagos para o último item.

**Opções consideradas - controle de concorrência:**
- Bloqueio pessimista da linha de estoque (simples e seguro).
- Bloqueio otimista com versão e retry (menos bloqueio, mais falhas a tratar).
- `UPDATE` condicional (`... WHERE quantidade >= :n`) conferindo as linhas afetadas.

**Decisão tomada:** Baixa imediata na criação do pedido utilizando `UPDATE` condicional atômico (`WHERE quantidade >= :n`) na tabela `estoque_unidades`, com expiração automática em 30 minutos via rotina agendada (`@Scheduled`).

**Quando o estoque é devolvido:** Em caso de recusa pelo gateway, qualquer cancelamento autorizado (cliente, atendente, gerente ou admin - inclusive durante o preparo na cozinha) ou expiração do prazo de pagamento pendente. 

**Prazo de expiração de pedido não pago:** 30 minutos (após esse período, o pedido transiciona automaticamente para `CANCELADO` e o estoque é restituído).  

**Justificativa:** Escolhi baixar o estoque na criação usando update condicional para blindar a operação contra overselling em horários de pico sem travar linhas com locks pessimistas, mitigando a retenção temporária com uma rotina de expiração automática.

**Impacto (tabelas, movimentações de estoque, testes de 409):** Implementação de query com validação de saldo afetado, criação da tabela de rastreabilidade `movimentacoes_estoque`, adição da coluna `expira_em` na tabela de pedidos, e configuração de um componente `@Scheduled` para varredura de pedidos expirados. Adicionalmente, para mitigar condições de corrida entre a rotina agendada de expiração (@Scheduled) e o processamento tardio de pagamento aos 30 minutos, o update de cancelamento por timeout validará explicitamente o status atual (WHERE status = 'AGUARDANDO_PAGAMENTO').

---

### Decisão 6 - Tentativas de pagamento

**Pergunta:** um pedido pode ter uma ou várias tentativas de pagamento?

**Opções consideradas:**
- A) Uma por pedido: mantém o `UNIQUE` em `pedido_id`; falha técnica vira beco sem saída.
- B) Várias por pedido, com no máximo uma aprovada: exige remover o `UNIQUE`.

**Distinção a registrar:** **recusa** (resposta do gateway) × **falha** (erro técnico/indisponibilidade).

A recusa é uma negativa de negócio retornada pelo gateway, fazendo o pedido ir para `PAGAMENTO_RECUSADO` com devolução imediata do estoque. Já a falha é um erro técnico ou indisponibilidade na comunicação; nesse caso, o pedido permanece como `AGUARDANDO_PAGAMENTO`, mantendo o estoque reservado para permitir que o cliente tente pagar novamente.  

**Decisão tomada:** Opção B - Permitir múltiplas tentativas de pagamento por pedido (relação 1:N), garantindo pela regra de negócio que exista no máximo uma tentativa com status `APROVADO`. 

**Status possíveis do pagamento e uso de PENDENTE:** `PENDENTE` (atribuído transitoriamente durante a chamada ao gateway externo, antes do retorno); se ocorrer timeout ou interrupção de rede sem resposta conclusiva, o status transiciona automaticamente para `FALHA`. Demais status: `APROVADO` e `RECUSADO`.  

**Justificativa:** Escolhi permitir múltiplas tentativas removendo a restrição `UNIQUE` de `pedido_id` para dar resiliência ao sistema contra instabilidades do gateway externo, garantindo que uma falha de rede não inutilize o pedido do cliente, assumindo o custo de validar no código e via conflito de status (409) que um pedido já pago não seja cobrado duas vezes.

**Impacto (tabela `pagamentos`, fluxo de recusa, testes T05/T10):** Remoção da constraint `UNIQUE` na chave estrangeira `pedido_id` da tabela `pagamentos`, inclusão da coluna `valor` (`DECIMAL(10,2) NOT NULL`, `ck_pagamentos_valor`) para registrar o valor cobrado em cada tentativa, criação de validação transacional que retorna 409 Conflict ao tentar pagar um pedido já `PAGO` ou `CANCELADO`, e cobertura nos cenários de teste de pagamento aprovado (T05), recusado (T10) e falha técnica.

---

## BLOCO B - Quem é quem

### Decisão 4 - Cliente anônimo (totem/balcão)

**Pergunta:** como registrar pedidos feitos sem cadastro e como o totem se autentica?

**Opções consideradas - cliente:**
- A) `cliente_id` anulável: honesto (não inventa cliente); consultas e relatórios precisam tratar `null`.
- B) Cliente genérico de sistema: mantém `NOT NULL`; concentra pedidos em um "usuário falso".

**Opções consideradas - autenticação do totem:**
- Usuário de serviço por unidade com JWT (credencial em variável de ambiente/seed).
- Endpoint público para totem (risco de segurança).

**Decisão tomada (cliente):** Opção B - Utilização de um usuário genérico de sistema ("Cliente Balcão/Totem") para preservar a restrição `NOT NULL` na chave estrangeira de clientes em pedidos totalmente anônimos, permitindo opcionalmente que o atendente informe um cliente devidamente cadastrado no balcão para direcionar o acúmulo de pontos.

**Decisão tomada (autenticação do totem):** Opção A - Utilização de um usuário de serviço específico por unidade autenticado via token JWT, com credenciais controladas por variáveis de ambiente ou carga inicial (seed). 

**Cliente anônimo acumula pontos?** Não. Apenas clientes devidamente cadastrados e identificados no sistema (seja via App/Web ou informados ativamente pelo atendente no momento do atendimento no balcão) possuem conta de fidelidade válida para acumular pontos.

**Justificativa:** Escolhi adotar um cliente genérico de sistema e um usuário de serviço por unidade para garantir a integridade referencial do banco de dados e a segurança das rotas, impedindo endpoints públicos desprotegidos, evitando valores nulos e oferecendo flexibilidade para o atendente vincular clientes cadastrados.

**Impacto (DER de pedidos, segurança, seed):** Garantia de que a coluna `cliente_id` na tabela `pedidos` permaneça obrigatória (`NOT NULL`), criação do registro padrão do cliente anônimo e do usuário de serviço da unidade no script de seed, e suporte ao vínculo opcional de cliente cadastrado nas requisições oriundas do balcão.

---

### Decisão 5 - Escopo por unidade

**Pergunta:** como os usuários internos ficam vinculados a uma unidade e o que cada perfil enxerga?

**Opções consideradas:**
- A) `usuarios.unidade_id` anulável (nulo para `CLIENTE` e `ADMIN`). Simples.
- B) Tabela usuário-unidade (N:N). Flexível; provavelmente exagero para o MVP.

**Decisão tomada:** Opção A - Adição da coluna `unidade_id` anulável na tabela `usuarios` (obrigatória para perfis operacionais de loja e `NULL` para `CLIENTE` e `ADMIN`), garantindo o isolamento lógico por unidade.

**O que cada perfil enxerga:** Cada perfil tem seu acesso restrito pelo seu vínculo de unidade extraído do token JWT, impedindo vazamento ou manipulação de dados entre filiais distintas.

| Perfil      | Escopo de dados                                                                                              |
| :---------- | :----------------------------------------------------------------------------------------------------------- |
| `CLIENTE`   | Enxerga apenas os próprios pedidos, seu saldo de fidelidade e o catálogo público de qualquer unidade.        |
| `ATENDENTE` | Enxerga e cria pedidos, consulta estoque e realiza entregas apenas da sua unidade vinculada.                 |
| `COZINHA`   | Enxerga e atualiza o status de preparo apenas dos pedidos pagos da sua unidade vinculada.                    |
| `GERENTE`   | Gerencia produtos, estoque, cancelamentos e consulta a auditoria apenas da sua unidade vinculada.            |
| `ADMIN`     | Visão global da matriz: gerencia unidades, usuários internos, catálogos e consulta auditoria de toda a rede. |

**Justificativa:** Escolhi vincular o usuário diretamente a uma única unidade via chave estrangeira anulável por ser uma solução simples e eficaz para isolar a operação de cada filial, evitando a complexidade de tabelas associativas N:N que não agregariam valor ao MVP.

**Impacto (DER, filtros por unidade do token, teste de 403 entre unidades):** Inclusão da FK `unidade_id` na tabela `usuarios` no DER, injeção do `unidadeId` nas claims do token JWT para filtrar consultas automaticamente nos Services, e criação de teste de segurança validando o bloqueio (`403 Forbidden`) caso um gerente tente acessar dados de outra unidade.

---

## BLOCO C - Contratos da API e tabelas de apoio

### Decisão 8 - Códigos de validação (400 × 422)

**Pergunta:** qual regra única define quando usar 400 e quando usar 422?

**Opções consideradas:**
- A) Tudo 400. Simples e comum no Spring.
- B) 400 para requisição malformada/ilegível e 422 para dados legíveis porém inválidos.

**Decisão tomada:** Adotar a Opção B - Utilizar HTTP 400 estritamente para requisições com sintaxe malformada ou JSON ilegível, e HTTP 422 para requisições estruturalmente legíveis, porém contendo dados inválidos, tipos incompatíveis ou violações de preenchimento.

**Classificação dos casos:**

| Caso                          | Código |
| :---------------------------- | :----- |
| JSON malformado               | 400    |
| Campo obrigatório ausente     | 422    |
| `canalPedido` ausente         | 422    |
| `canalPedido` fora do enum    | 422    |
| Tipo errado em campo numérico | 422    |
| Quantidade negativa ou zero   | 422    |
| E-mail em formato inválido    | 422    |

**Justificativa:** Separei rigorosamente o 400 do 422 para distinguir falhas de sintaxe do transporte de erros de preenchimento de dados, garantindo retornos claros para quem consome a API.

**Impacto (handler global, testes de validação):** Configuração do `GlobalExceptionHandler` (`@ControllerAdvice`) capturando `MethodArgumentNotValidException` (Bean Validation) e `HttpMessageNotReadableException`. Como o Spring retorna 400 por padrão na desserialização de enums ou tipos inválidos (`InvalidFormatException`), o handler inspecionará a causa raiz da exceção para mapear essas falhas de formato de campo para HTTP 422, reservando o 400 apenas para sintaxe JSON quebrada. Cobertura nos testes de contrato da API.

---

### Decisão 9 - Paginação

**Pergunta:** a página começa em 0 ou 1, e qual é o formato único das listagens?

**Opções consideradas:**
- A) Expor `page` base 1 (como o roteiro) e converter internamente (Spring Data é base 0).
- B) Expor base 0 e documentar.

**Decisão tomada:**  Opção A - Expor page iniciando em 1 (base 1) nos parâmetros da API e converter internamente para base 0 (padrão do Spring Data), devolvendo todas as listagens dentro de um DTO de paginação padronizado.

**Envelope de resposta (campos):** content (lista dos itens), page (página atual em base 1), limit (tamanho da página), totalElements (total de registros) e totalPages (total de páginas).

**Valor padrão e teto de `limit`:** Padrão de 10 registros por página (limit=10), com teto máximo rígido de 50 registros por requisição (limit <= 50) para evitar sobrecarga no banco de dados em horários de pico.

**Justificativa:** Escolhi expor a paginação em base 1 dentro de um envelope JSON enxuto e com teto máximo de itens para tornar o contrato da API mais intuitivo para os consumidores e proteger a performance do servidor contra consultas massivas, assumindo o pequeno custo de converter os índices entre o controller e o Spring Data.

**Impacto (todas as listagens, Swagger, testes):** Criação de um DTO genérico PagedResponseDTO<T>, aplicação obrigatória de paginação em todos os endpoints de listagem (GET), documentação dos parâmetros page e limit no Swagger/OpenAPI e validação dos limites nos testes de integração.

---

### Decisão 10 - Auditoria

**Pergunta:** quais ações são registradas, com quais campos, e quem consulta?

**Ações a auditar**:
- [x] Criação de pedido
- [x] Cancelamento de pedido
- [x] Mudança de status
- [x] Movimentação de estoque
- [x] Tentativa de pagamento
- [x] Concessão/revogação de consentimento
- [x] Acesso de gerente a dados de cliente

**Campos do registro:** `id`, `usuario_id` (quem executou), `acao` (tipo de evento), `entidade_afetada` (ex: `PEDIDO`, `ESTOQUE`, `PAGAMENTO`), `entidade_id` (ID do registro afetado), `canal` (canal de origem, quando aplicável), `detalhes` (resumo textual das alterações), `request_id` (rastreabilidade de requisição) e `criado_em` (timestamp da ocorrência).

**Estratégia de gravação:** Síncrona, executada diretamente dentro da mesma transação da operação principal.

**Quem consulta e com qual escopo:** O `GERENTE` consulta os logs de auditoria restritos à sua unidade vinculada, enquanto o `ADMIN` possui visão global de auditoria para toda a rede.

**Justificativa:** Escolhi gravar os logs de auditoria de forma síncrona na mesma transação para garantir que nenhuma operação sensível ocorra sem o respectivo registro de segurança, evitando perda de dados em caso de falhas e simplificando a testabilidade.

**Impacto (tabela `auditoria`, `GET /auditoria`, teste de log):** Criação da tabela física `auditoria` no DER, inserção síncrona do log nos services críticos, desenvolvimento do endpoint restrito `GET /auditoria` com filtragem por unidade e perfil, e testes automatizados validando a gravação transacional dos eventos.

---

### Decisão 11 - Idempotency-Key

**Pergunta:** o `POST /pedidos` vai evitar pedidos duplicados por retentativa? Entra no MVP ou fica como proposta?

**Opções consideradas:**
- A) Implementar: exige tabela de chaves, hash do corpo e prazo de validade.
- B) Documentar como **Proposto** e justificar (válido para o MVP).

**Decisão tomada:** Opção B - Documentar como Proposto no escopo do MVP acadêmico.

**Se implementar:** Não aplicável no MVP; documentado como melhoria futura.

**Justificativa:** Escolhi documentar a chave de idempotência (`Idempotency-Key`) como proposta e fora do MVP para focar os esforços de desenvolvimento nos fluxos críticos obrigatórios, mitigando o risco de duplicidade em retentativas através das travas de negócio atômicas e do controle de conflitos de estado já existentes na API.

**Impacto (tabela extra, teste, quadro Implementado × Proposto):** Inclusão do conceito no documento de requisitos e no quadro de rastreabilidade, sem a necessidade de criar tabelas de controle de hash ou headers adicionais na primeira versão executável da API.

---

## BLOCO D - Código e infraestrutura

### Decisão 12 - Repositórios

**Pergunta:** como organizar a persistência respeitando as camadas?

**Opções consideradas:**
- A) Interface no `domain` + implementação JPA na `infrastructure`. Mais puro, isola o framework.
- B) Spring Data JPA direto em `domain.repository`. Mais rápido; o domínio depende do framework.

**Decisão tomada:** Opção B pragmática - Utilizar interfaces do Spring Data JPA diretamente na camada de domínio, assumindo esta como uma **segunda concessão arquitetural** explícita (além das anotações JPA da Decisão 13), divergindo intencionalmente do modelo clássico de isolamento de infraestrutura sugerido pelo roteiro acadêmico.

**Justificativa:** Escolhi estender as interfaces diretamente com o Spring Data JPA para acelerar o desenvolvimento do MVP acadêmico e simplificar a estrutura de persistência, assumindo de forma consciente o acoplamento do domínio com o framework Spring em troca de maior agilidade e produtividade no projeto.

**Impacto (estrutura de pacotes, regra de dependência):** Simplificação da estrutura em pacotes dentro de `domain/repository`, onde as entidades e repositórios se comunicam nativamente sem classes intermediárias de infraestrutura, com registro formal dessa escolha para defesa em avaliação acadêmica.

---

### Decisão 13 - Entidades JPA

**Opções consideradas:**
- A) Anotações JPA nas entidades de domínio (pragmático; documentar a concessão).
- B) Classes de domínio e de persistência separadas, com mappers (mais puro, mais trabalho).

**Decisão tomada:** Opção A - Utilizar anotações JPA diretamente nas entidades de domínio, adotando uma abordagem pragmática para o projeto acadêmico.

**Justificativa:** Escolhi aplicar as anotações JPA diretamente nas classes de domínio de forma pragmática para evitar a duplicação desnecessária de modelos e a complexidade de criar classes de persistência separadas e mappers manuais, ganhando agilidade no desenvolvimento do MVP acadêmico.

**Impacto:** Redução significativa na verbosidade e na quantidade de arquivos do projeto, simplificação do mapeamento relacional com o Spring Data JPA, e registro explícito dessa concessão arquitetural na documentação para fins de avaliação acadêmica.

---

### Decisão 14 - Idioma do código

**Decisão tomada (pacotes, classes, exceções, DTOs, banco e commits):** 
- **Pacotes, classes, métodos, atributos, entidades e exceções:** Em inglês (ex: `Order`, `Customer`, `InvalidStatusTransitionException`, `PagedResponseDTO`), mantendo a compatibilidade natural com o ecossistema Spring Boot e o diagrama de classes.
- **DTOs de request/response (borda HTTP):** Em português, espelhando os nomes do contrato JSON (ex.: `senha`, `quantidade`, `itens`), para que erros de validação e desserialização mantenham o mesmo caminho do payload.
- **Tabelas e colunas do banco de dados:** Em português (`pedidos`, `cliente_id`), atendendo estritamente ao DER.
- **Enums, campos JSON de request/response e códigos de erro:** Em português (`AGUARDANDO_PAGAMENTO`, `canalPedido`, `TRANSICAO_STATUS_INVALIDA`), cumprindo o contrato do roteiro acadêmico.
- **Mapeamento DTO ↔ Entidade:** Conversão explícita realizada em camadas de serviço ou mappers dedicados, fazendo a ponte entre os DTOs em português e o domínio em inglês.
- **Commits e documentação:** Em português.
  
**Convenção de commits (idioma e prefixos):** Utilizar o padrão *Conventional Commits* em português, com os prefixos padronizados (`feat:`, `fix:`, `refactor:`, `docs:`, `chore:`, `test:`).
  
**Justificativa:** Adotei o núcleo de domínio, entidades e exceções em inglês para seguir as convenções do ecossistema Spring Boot, mas mantive os DTOs de borda alinhados aos nomes do JSON em português para evitar divergências em `details[].field` (inclusive em campos aninhados como `itens[0].quantidade`) sem depender de tradução frágil no handler de erros. Banco, enums e contratos seguem em português, com a ponte feita via ORM e mappers.

**Impacto (padronização de classes, DTOs e mensagens de contrato):** Ajuste de nomenclaturas nos DTOs de borda e mappers, consistência entre erros do Bean Validation e do Jackson no `GlobalExceptionHandler`, alinhamento estrito dos payloads JSON com o roteiro e coerência com a documentação.

---

### Decisão 15 - JWT

**Decisão tomada:**
- **Tempo de expiração:** 2 horas (7200 segundos) para todos os perfis (incluindo usuários de serviço dos totens de autoatendimento, que realizam login automático para operar dentro dessa janela).
- **Algoritmo de assinatura:** HMAC-SHA256 (HS256).
- **Onde fica o segredo:** Em variável de ambiente do sistema operacional ou container, nomeada `JWT_SECRET` (com mínimo de 256 bits / 32 caracteres).
- **Refresh token e logout:** Documentados como Proposto (fora do MVP). No MVP, a API opera de forma puramente stateless, delegando o descarte do token ao cliente no logout.

**Justificativa:** Escolhi o padrão JWT stateless assinado com HS256 e segredo externalizado via variável de ambiente para garantir autenticidade, integridade e escalabilidade sem estado no servidor, abrindo mão do controle ativo de revogação (blacklist/refresh token) no MVP em favor da simplicidade operacional e segurança contra vazamento de credenciais no repositório.

**Impacto (.env.example, application.yml, segurança):** Criação da variável `JWT_SECRET` no arquivo modelo `.env.example` (garantindo que o `.env` real esteja no `.gitignore`), mapeamento via `${JWT_SECRET}` no `application.yml`, implementação de filtro de segurança (`OncePerRequestFilter`) no Spring Security para validar assinatura e extrair `usuarioId`, `perfil` e `unidadeId` das claims do token.

---

## BLOCO E - Fidelidade e LGPD


### Decisão 7 - Fidelidade e consentimento

**Pontos decididos:**

| Ponto                                                       | Decisão                                                                                                                                                                                                                                                  |
| :---------------------------------------------------------- | :------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Regra de acúmulo de pontos                                  | 1 ponto a cada R$ 1,00 gasto em pedidos concluídos.                                                                                                                                                                                                      |
| Momento do crédito e verificação                            | Automaticamente quando o pedido atinge o status `ENTREGUE`, momento em que o sistema valida obrigatoriamente a vigência de consentimento ativo do usuário.                                                                                               |
| Resgate: implementado ou proposto?                          | Documentado como **Proposto** (fora do MVP para focar nos fluxos principais).                                                                                                                                                                            |
| Regra de resgate (se houver)                                | Não aplicável no MVP (proposto para versão futura: conversão de 100 pontos = R$ 10,00 de desconto).                                                                                                                                                      |
| Histórico de pontos (tabela própria?)                       | Sim, através da tabela `fidelidade_movimentacoes` para rastrear entradas e saídas de pontos com auditoria.                                                                                                                                               |
| Consentimento: campos (data, versão do termo, revogação...) | `id`, `usuario_id`, `versao_termo`, `status_consentimento` (ativo/revogado), `data_consentimento` e `data_revogacao`.                                                                                                                                    |
| O que acontece ao revogar                                   | O status do consentimento muda para revogado, o acúmulo de novos pontos cessa imediatamente e o saldo atual de pontos é **congelado** (inacessível para resgates ou campanhas), mantendo o histórico intacto para fins de auditoria e obrigações legais. |
| O que acontece se consentir de novo                         | Um novo registro de consentimento é criado com nova versão e data, o saldo de pontos anteriormente congelado é **reativado** e o acúmulo de pontos em novos pedidos entregues é retomado.                                                                |
| Coleta de idade/data de nascimento?                         | Não coletada no MVP, seguindo estritamente o princípio da minimização de dados da LGPD.                                                                                                                                                                  |

**Justificativa:** Estruturei o acúmulo vinculado à entrega com verificação síncrona de consentimento para garantir conformidade legal, definindo claramente o congelamento e a reativação do saldo para evitar ambiguidades jurídicas no MVP.

**Impacto (tabelas `fidelidades`, `fidelidade_movimentacoes`, `consentimentos`; endpoints; testes):** Criação das tabelas relacionais de fidelidade e LGPD no DER, desenvolvimento dos endpoints de gestão de consentimento e consulta de saldo, e testes de integração validando o bloqueio de crédito sem consentimento ativo e o comportamento de congelamento/reativação de saldo.

---

### Consequências para o DER

| Tabela / campo                             | Alteração                                                                                                                                                                           | Vem da decisão #  |
| :----------------------------------------- | :---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | :---------------- |
| `usuarios.unidade_id`                      | Adição de FK anulável para isolamento operacional por filial.                                                                                                                       | Decisão 5         |
| `usuarios.ativo`                           | Inclusão de campo booleano para controle de status (soft-delete / desativação de usuários).                                                                                         | Decisão 5         |
| `produtos` / `estoque_unidades`            | Ajuste na tabela de estoque por unidade para garantir unicidade composta (unidade_id, produto_id) e inclusão do campo ativo para controle de catálogo local.                        | Decisão 3         |
| `produtos.percentual_desconto_sazonal`     | Adição de campo percentual opcional para suporte a campanhas sazonais de produtos específicos.                                                                                      | RF-13 (Campanhas) |
| `pedidos.cliente_id`                       | Mantido obrigatório, apontando para o cliente genérico de sistema quando o pedido for anônimo (totem/balcão).                                                                       | Decisão 4         |
| `pedidos.desconto`                         | Inclusão de campo numérico para registro de valores abatidos por campanhas sazonais ou futuros resgates de fidelidade.                                                              | RF-13 (Campanhas) |
| `pedidos.expira_em`                        | Adição de campo de data/hora limite para expiração do pagamento pendente (30 minutos).                                                                                              | Decisão 3         |
| `movimentacoes_estoque`                    | Criação de tabela para rastrear entradas e saídas de estoque vinculadas à criação, recusa ou cancelamento.                                                                          | Decisão 3         |
| `pagamentos`                               | Renomeada (antiga pagamentos_mock), remoção da constraint `UNIQUE` em `pedido_id`, inclusão dos status `FALHA`/`PENDENTE` e índice único parcial (máximo um `APROVADO` por pedido). | Decisão 6         |
| `pagamentos.valor`                         | Adição de coluna monetária (`DECIMAL(10,2) NOT NULL`, `>= 0`) para registrar o valor cobrado em cada tentativa de pagamento e alinhar ao DER/dicionário.                            | Decisão 6         |
| `fidelidades` / `fidelidade_movimentacoes` | Criação de tabelas para controle de saldo de pontos e histórico de movimentação.                                                                                                    | Decisão 7         |
| `consentimentos`                           | Criação de tabela dedicada ao controle de LGPD, termos e histórico de consentimento por usuário (removendo booleano direto).                                                        | Decisão 7         |
| `auditoria`                                | Criação de tabela centralizada de logs com a inclusão da coluna `unidade_id` (FK anulável) para viabilizar o filtro restrito do gerente por unidade.                                | Decisão 10        |
| *Chaves de Idempotência*                   | Nenhuma tabela criada (recurso documentado exclusivamente como Proposto para o MVP).                                                                                                | Decisão 11        |

---

### Pendências resolvidas (DER e dicionário de dados)

- **P1 (`produtos.ativo`):** Resolvida — `produtos.ativo` (`BOOLEAN NOT NULL DEFAULT true`) controla a disponibilidade global do produto na rede (RF-05), separada de `estoque_unidades.ativo` (disponibilidade na filial).
- **P2 (`auditoria.unidade_id`):** Resolvida — `auditoria.unidade_id` (`BIGINT NULL`, `FK` para `unidades.id`) permite filtrar os registros de auditoria por filial para o perfil `GERENTE` (Decisão 10).
- **P4 (`formaPagamento` fora de `POST /pedidos`):** Resolvida — o método de pagamento pertence a `pagamentos.metodo` no fluxo de pagamento (`POST /pagamentos/processar`), não devendo ser exigido em `POST /pedidos` (Decisão 1).
- **P5 (Fidelidade e consentimento LGPD):** Resolvida — o crédito de pontos exige consentimento LGPD ativo (RN-11/RN-12), e a revogação congela o saldo atual até eventual novo consentimento (Decisão 7).
- **P6 (Valores de `tipo` em movimentações):** Resolvida — `movimentacoes_estoque.tipo` usa `ENTRADA`, `SAIDA`, `BAIXA_PEDIDO` e `DEVOLUCAO_PEDIDO`, e `fidelidade_movimentacoes.tipo` usa `CREDITO` e `DEBITO`.
- **P7 (`pedidos.valor_total` líquido):** Resolvida — `pedidos.valor_total` representa o valor líquido final após descontos (`soma(quantidade * preco_unitario) - desconto`, RN-05).
- **`pagamentos.valor` (V5 × DER):** Resolvida — coluna `valor` (`DECIMAL(10,2) NOT NULL`, `ck_pagamentos_valor`) mantida na `V5__criar_pagamentos.sql` e incorporada ao `dicionario-de-dados.md` (Decisão 6).

_Pendências em aberto (fase de contratos): **P3**, **P8** e **P9**._

---

## Checklist de fechamento do portão

- ☑ Todas as 15 decisões estão com status ☑
- ☑ Todas têm justificativa escrita por mim
- ☑ O quadro-resumo do início foi preenchido
- ☑ As consequências para o DER foram listadas
- ☑ `requisitos.md` foi atualizado (status e ambiguidades coerentes com as decisões)
- ☑ Commit feito: `docs: alinha requisitos.md às decisões de arquitetura`
