# Contratos: autenticação e usuários

Todo erro usa o mesmo JSON (`error`, `message`, `details`, `timestamp`, `path`, `requestId`). JSON ilegível ou corpo ausente retorna **400** `JSON_MALFORMADO`. Campos desconhecidos são ignorados. Rotas protegidas exigem `Authorization: Bearer <token>`.

## 1. Login

**Finalidade:** Autenticar por e-mail e senha e emitir o token JWT (RF-02).

**Método e rota:** `POST /auth/login`

**Perfis:** Público.

**Parâmetros:** Nenhum. Corpo: `email` (obrigatório, formato de e-mail, até 160) e `senha` (obrigatória).

**Request**

```json
{
  "email": "cliente.demo@raizesdonordeste.local",
  "senha": "sua-senha"
}
```

**Response**

```json
{
  "accessToken": "<jwt>",
  "tokenType": "Bearer",
  "expiresIn": 7200,
  "usuario": {
    "id": 5,
    "nome": "Maria Cliente Demo",
    "email": "cliente.demo@raizesdonordeste.local",
    "perfil": "CLIENTE",
    "unidadeId": null,
    "ativo": true,
    "criadoEm": "2026-12-25T12:00:00Z"
  }
}
```

**Status codes**

| Status | Quando |
|---|---|
| 200 | Login realizado. |
| 401 | `CREDENCIAIS_INVALIDAS`: e-mail inexistente, usuário inativo ou senha errada (mesma resposta). |
| 422 | `VALIDACAO_FALHOU`: campo ausente ou inválido. |

**Formato de erro**

```json
{
  "error": "CREDENCIAIS_INVALIDAS",
  "message": "E-mail ou senha inválidos.",
  "details": [],
  "timestamp": "2026-12-25T12:00:00Z",
  "path": "/auth/login",
  "requestId": "3f1c2a9e-7b4d-4c1a-9f2e-8d5b6a7c9e10"
}
```

## 2. Autocadastro de cliente

**Finalidade:** Cadastrar um cliente. O perfil é sempre `CLIENTE` (RF-01, RN-16).

**Método e rota:** `POST /usuarios`

**Perfis:** Público.

**Parâmetros:** Nenhum. Corpo: `nome` (até 120), `email` (até 160), `senha` (8 a 72 caracteres e no máximo 72 bytes em UTF-8). Sem cabeçalho `Location` na resposta.

**Request**

```json
{
  "nome": "João Silva",
  "email": "joao@email.com",
  "senha": "senha-segura-123"
}
```

**Response**

```json
{
  "id": 12,
  "nome": "João Silva",
  "email": "joao@email.com",
  "perfil": "CLIENTE",
  "unidadeId": null,
  "ativo": true,
  "criadoEm": "2026-12-25T12:00:00Z"
}
```

**Status codes**

| Status | Quando |
|---|---|
| 201 | Cliente criado. |
| 409 | `EMAIL_JA_CADASTRADO`. Em cadastros simultâneos do mesmo e-mail, pode vir `CONFLITO_DE_DADOS`. |
| 422 | `VALIDACAO_FALHOU` (campos) ou `REGRA_NEGOCIO_VIOLADA` (senha acima de 72 bytes). |

**Formato de erro**

```json
{
  "error": "EMAIL_JA_CADASTRADO",
  "message": "E-mail já cadastrado.",
  "details": [],
  "timestamp": "2026-12-25T12:00:00Z",
  "path": "/usuarios",
  "requestId": "3f1c2a9e-7b4d-4c1a-9f2e-8d5b6a7c9e10"
}
```

## 3. Criar usuário interno

**Finalidade:** Criar usuários da operação e da matriz com perfil e unidade (RF-01).

**Método e rota:** `POST /usuarios/internos`

**Perfis:** `ADMIN`: qualquer perfil, exceto `CLIENTE`. `GERENTE`: só `ATENDENTE` e `COZINHA`, na própria unidade.

**Parâmetros:** Nenhum. Corpo: `nome`, `email`, `senha` (mesmas regras do autocadastro), `perfil` (obrigatório) e `unidadeId` (obrigatório para perfis de unidade quando quem cria é `ADMIN`; proibido para `ADMIN`; opcional para `GERENTE`, que usa a própria unidade).

**Request**

```json
{
  "nome": "Ana Souza",
  "email": "ana@raizesdonordeste.local",
  "senha": "senha-segura-123",
  "perfil": "ATENDENTE",
  "unidadeId": 1
}
```

**Response**

```json
{
  "id": 13,
  "nome": "Ana Souza",
  "email": "ana@raizesdonordeste.local",
  "perfil": "ATENDENTE",
  "unidadeId": 1,
  "ativo": true,
  "criadoEm": "2026-12-25T12:00:00Z"
}
```

**Status codes**

| Status | Quando |
|---|---|
| 201 | Usuário criado. |
| 401 | `NAO_AUTENTICADO`: token ausente, inválido ou expirado. |
| 403 | `ACESSO_NEGADO` (perfil sem acesso à rota) ou `OPERACAO_NAO_PERMITIDA` (limites do gerente). |
| 404 | `RECURSO_NAO_ENCONTRADO`: unidade inexistente. |
| 409 | `EMAIL_JA_CADASTRADO`. |
| 422 | `VALIDACAO_FALHOU` ou `REGRA_NEGOCIO_VIOLADA` (unidade inativa, ausente ou indevida, perfil `CLIENTE`, senha acima de 72 bytes). A validação dos campos ocorre antes da checagem de perfil. |

**Formato de erro**

```json
{
  "error": "OPERACAO_NAO_PERMITIDA",
  "message": "Gerente só pode criar usuários ATENDENTE e COZINHA.",
  "details": [],
  "timestamp": "2026-12-25T12:00:00Z",
  "path": "/usuarios/internos",
  "requestId": "3f1c2a9e-7b4d-4c1a-9f2e-8d5b6a7c9e10"
}
```

## 4. Meu usuário

**Finalidade:** Consultar os dados do usuário autenticado, identificado pelo token (RN-17).

**Método e rota:** `GET /usuarios/me`

**Perfis:** Qualquer usuário autenticado.

**Parâmetros:** Nenhum.

**Request**

Sem corpo.

**Response**

```json
{
  "id": 12,
  "nome": "João Silva",
  "email": "joao@email.com",
  "perfil": "CLIENTE",
  "unidadeId": null,
  "ativo": true,
  "criadoEm": "2026-12-25T12:00:00Z"
}
```

**Status codes**

| Status | Quando |
|---|---|
| 200 | Dados retornados. |
| 401 | `NAO_AUTENTICADO`. |
| 404 | `RECURSO_NAO_ENCONTRADO`: o usuário do token não existe mais. |

**Formato de erro**

```json
{
  "error": "NAO_AUTENTICADO",
  "message": "Credenciais de autenticação ausentes ou inválidas.",
  "details": [],
  "timestamp": "2026-12-25T12:00:00Z",
  "path": "/usuarios/me",
  "requestId": "3f1c2a9e-7b4d-4c1a-9f2e-8d5b6a7c9e10"
}
```
