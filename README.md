# Raízes do Nordeste API

API REST de back-end para a operação multicanal da rede **Raízes do Nordeste**: pedidos, estoque por unidade, pagamento simulado, fidelidade com consentimento (LGPD) e auditoria.

| Item | Informação |
| :--- | :--- |
| Trabalho | Projeto Multidisciplinar, trilha Back-End |
| Fluxo crítico | **Fluxo A:** Pedido → Pagamento mock → Atualização de status |
| Aluno | Thomaz de Aquino Collet e Silva |
| RU | 5107245 |
| Disciplina | ... |


> **Estado atual: em desenvolvimento.** A documentação de análise, a modelagem e as migrations estão prontas. Endpoints, autenticação JWT, Swagger funcional, coleção Postman e testes das regras de negócio ainda serão implementados.

---

## Sumário

- [Raízes do Nordeste API](#raízes-do-nordeste-api)
  - [Sumário](#sumário)
  - [Links de avaliação](#links-de-avaliação)
  - [Tecnologias](#tecnologias)
  - [Pré-requisitos](#pré-requisitos)
  - [Como executar](#como-executar)
    - [1. Clonar o repositório](#1-clonar-o-repositório)
    - [2. Criar o arquivo `.env`](#2-criar-o-arquivo-env)
    - [3. Preencher as variáveis](#3-preencher-as-variáveis)
    - [4. Subir o banco de dados](#4-subir-o-banco-de-dados)
    - [5. Iniciar a API](#5-iniciar-a-api)
    - [6. Acessar o Swagger](#6-acessar-o-swagger)
    - [7. Parar ou reiniciar o banco](#7-parar-ou-reiniciar-o-banco)
  - [Banco de dados, migrations e seed](#banco-de-dados-migrations-e-seed)
    - [Perfis de execução](#perfis-de-execução)
    - [Banco de testes](#banco-de-testes)
  - [Usuários de demonstração](#usuários-de-demonstração)
    - [Dados úteis para os testes](#dados-úteis-para-os-testes)
  - [Como testar](#como-testar)
    - [Postman (pendente)](#postman-pendente)
    - [Testes automatizados](#testes-automatizados)
  - [Estrutura do repositório](#estrutura-do-repositório)
  - [Documentação](#documentação)
  - [Escopo](#escopo)

---

## Links de avaliação

| Recurso | Endereço | Situação |
| :--- | :--- | :--- |
| Repositório | ... | Pendente |
| Swagger UI (local) | <http://localhost:8080/swagger-ui.html> | Pendente |
| Coleção Postman | `postman/raizes-do-nordeste.postman_collection.json` | Pendente |
| Ambiente Postman | `postman/raizes-do-nordeste.postman_environment.json` | Pendente |
| OpenAPI | `docs/openapi.yaml` | Pendente |

---

## Tecnologias

| Tecnologia | Versão |
| :--- | :--- |
| Java | 21 |
| Spring Boot | 4.2.1 |
| Maven (via wrapper) | 3.10.2 |
| PostgreSQL | 16 |
| Flyway | gerenciada pelo Spring Boot |
| Spring Data JPA e Spring Security | gerenciadas pelo Spring Boot |
| JJWT | 0.12.6 |
| springdoc-openapi | 3.0.0 |

---

## Pré-requisitos

- Git
- JDK 21
- Docker com Docker Compose

Não é preciso instalar o Maven: o projeto usa o Maven Wrapper.

---

## Como executar

Todos os comandos são executados na raiz do projeto.

### 1. Clonar o repositório

```bash
git clone <URL_DO_REPOSITORIO>
cd raizes-do-nordeste-api
```

### 2. Criar o arquivo `.env`

Linux ou macOS:

```bash
cp .env.example .env
```

Windows (PowerShell):

```powershell
Copy-Item .env.example .env
```

### 3. Preencher as variáveis

| Variável | Para que serve |
| :--- | :--- |
| `DB_NAME` | Nome do banco de desenvolvimento |
| `DB_USER` | Usuário do PostgreSQL |
| `DB_PASSWORD` | Senha do PostgreSQL |
| `DB_PORT` | Porta do PostgreSQL na máquina local (normalmente `5432`) |
| `JWT_SECRET` | Segredo de assinatura dos tokens, com no mínimo 32 caracteres |
| `DB_NAME_TEST` | Nome do banco de testes (só é necessário para os testes) |

Não use aspas, espaços ao redor do `=` nem o caractere `$` nos valores. O arquivo `.env` não é versionado.

### 4. Subir o banco de dados

```bash
docker compose up -d
docker compose ps
```

Aguarde o serviço do PostgreSQL aparecer como `healthy`.

### 5. Iniciar a API

Linux ou macOS:

```bash
./mvnw spring-boot:run
```

Windows (PowerShell):

```powershell
.\mvnw.cmd spring-boot:run
```

### 6. Acessar o Swagger

<http://localhost:8080/swagger-ui.html> (pendente até a configuração de segurança e os endpoints serem implementados).

### 7. Parar ou reiniciar o banco

Encerre a API com `Ctrl+C`. Para parar o banco, mantendo os dados:

```bash
docker compose down
```

Para recriar o banco do zero:

```bash
docker compose down -v
```

> **Atenção:** a opção `-v` apaga o volume e **todos os dados** do banco.

---

## Banco de dados, migrations e seed

O Flyway aplica as migrations automaticamente quando a API inicia.

| Migration | Conteúdo |
| :--- | :--- |
| V1 | Unidades e usuários |
| V2 | Produtos e estoque por unidade |
| V3 | Pedidos e itens |
| V4 | Movimentações de estoque |
| V5 | Pagamentos |
| V6 | Consentimentos e fidelidade |
| V7 | Auditoria |
| V8 | Índices |
| V9 | Dados essenciais (cliente genérico de sistema) |
| V100 | Dados de demonstração (`db/seed`, somente no perfil `dev`) |

### Perfis de execução

| Perfil | Uso | Seed de demonstração | Simulação de pagamento |
| :--- | :--- | :--- | :--- |
| `dev` (padrão) | Desenvolvimento e avaliação | Sim | Habilitada |
| `test` | Testes | Não | Habilitada |

A simulação do resultado do pagamento só é aceita em `dev` e `test` (RN-18). O processamento de pagamento ainda será implementado.

Para escolher o perfil:

```bash
# Linux ou macOS
SPRING_PROFILES_ACTIVE=test ./mvnw spring-boot:run
```

```powershell
# Windows (PowerShell)
$env:SPRING_PROFILES_ACTIVE="test"
.\mvnw.cmd spring-boot:run
```

No PowerShell, a variável continua definida até o terminal ser fechado. Para removê-la: `Remove-Item Env:SPRING_PROFILES_ACTIVE`.

### Banco de testes

Com o PostgreSQL em execução, crie o banco informado em `DB_NAME_TEST`, substituindo os valores entre `< >`:

```bash
docker compose config --services
docker compose exec <SERVICO> psql -U <DB_USER> -d <DB_NAME> -c "CREATE DATABASE <DB_NAME_TEST>;"
```

---

## Usuários de demonstração

Criados pelo seed no perfil `dev`. Senha de todos: `Senha@123`. O login estará disponível quando a autenticação for implementada.

| E-mail | Perfil | Unidade |
| :--- | :--- | :--- |
| `admin@raizesdonordeste.local` | `ADMIN` | Toda a rede |
| `gerente.boaviagem@raizesdonordeste.local` | `GERENTE` | Recife - Boa Viagem |
| `cozinha.boaviagem@raizesdonordeste.local` | `COZINHA` | Recife - Boa Viagem |
| `atendente.boaviagem@raizesdonordeste.local` | `ATENDENTE` | Recife - Boa Viagem |
| `cliente.demo@raizesdonordeste.local` | `CLIENTE` | Não se aplica |
| `cliente2.demo@raizesdonordeste.local` | `CLIENTE` | Não se aplica |
| `totem.recife@raizesdonordeste.local` | `ATENDENTE` (serviço do totem) | Recife |
| `totem.fortaleza@raizesdonordeste.local` | `ATENDENTE` (serviço do totem) | Fortaleza |

Há ainda o cliente genérico `cliente.anonimo@raizesdonordeste.local`, usado em pedidos anônimos. Ele é inativo e não faz login.

> Todos os dados são **fictícios** e servem apenas para demonstração local. O seed não deve ser usado em produção.

### Dados úteis para os testes

- Duas unidades e quatro produtos.
- **Cuscuz Junino:** produto sazonal com 15% de desconto, inativo em Fortaleza.
- **Suco de Cajá:** saldo 2, para provocar o erro `409 ESTOQUE_INSUFICIENTE`.

---

## Como testar

### Postman (pendente)

1. Execute a API no perfil `dev`, para que o seed esteja disponível.
2. Importe a coleção e o ambiente da pasta `postman/`.
3. Selecione o ambiente e confira a variável `baseUrl`.
4. Execute primeiro o login, que grava a variável `token`.
5. Execute os cenários na ordem da coleção (T01 em diante).

Plano de testes: _a preencher_.

### Testes automatizados

Há apenas o teste de inicialização do contexto da aplicação. Os testes JUnit das regras de negócio ainda não foram implementados. Com o banco em execução e o banco de testes criado:

```bash
# Linux ou macOS
SPRING_PROFILES_ACTIVE=test ./mvnw test
```

```powershell
# Windows (PowerShell)
$env:SPRING_PROFILES_ACTIVE="test"
.\mvnw.cmd test
```

---

## Estrutura do repositório

```text
raizes-do-nordeste-api/
├── docs/                      # Documentação e diagramas
├── postman/                   # Coleção e ambiente (pendente)
├── src/
│   ├── main/
│   │   ├── java/br/com/raizesdonordeste/
│   │   │   ├── api/             # Controllers, DTOs e tratamento de erros
│   │   │   ├── application/     # Casos de uso, transações e portas
│   │   │   ├── domain/          # Entidades, regras e repositórios
│   │   │   └── infrastructure/  # Segurança, pagamento mock, logs e jobs
│   │   └── resources/           # Configurações, migrations e seed
│   └── test/                  # Testes
├── .env.example
├── docker-compose.yml
├── mvnw / mvnw.cmd
└── pom.xml
```

---

## Documentação

| Documento | Conteúdo |
| :--- | :--- |
| [Requisitos](docs/requisitos.md) | Requisitos funcionais e não funcionais, regras de negócio e premissas |
| [Decisões](docs/decisoes.md) | As 15 decisões de arquitetura e suas justificativas |
| [Dicionário de dados](docs/dicionario-de-dados.md) | Tabelas, colunas, restrições e índices |
| [Casos de uso](docs/diagramas/casos-de-uso.drawio) | Quatro páginas, por módulo |
| [DER](docs/diagramas/der.drawio) | Modelo entidade-relacionamento |
| [Classes](docs/diagramas/classes-dominio.drawio) | Classes de domínio e porta de pagamento |
| [Contratos da API](docs/contratos-api.md) | Contrato de cada endpoint (a preencher) |
| [LGPD](docs/lgpd.md) | Dados pessoais e direitos do titular (a preencher) |
| [Rastreabilidade](docs/rastreabilidade.md) | Requisito, endpoint, tabela e teste (a preencher) |

Os arquivos `.drawio` podem ser abertos em [app.diagrams.net](https://app.diagrams.net).

---

## Escopo

| Situação | Itens |
| :--- | :--- |
| **Previsto para o MVP** | Autenticação e perfis, unidades, cardápio e estoque, pedido com canal, pagamento mock, status e cancelamento, expiração de pedidos, fidelidade com consentimento, auditoria |
| **Parcial** | Promoções (desconto sazonal), desempenho e disponibilidade em pico |
| **Proposto** | Resgate de pontos, `Idempotency-Key`, relatórios para a matriz, refresh token e logout |
| **Fora do escopo** | Pagamento real, front-end, entrega, emissão fiscal, estorno financeiro, notificações |

O quadro detalhado está na [seção 12 dos requisitos](docs/requisitos.md#12-quadro-implementado--proposto-atualizar-ao-fim-de-cada-fase).
