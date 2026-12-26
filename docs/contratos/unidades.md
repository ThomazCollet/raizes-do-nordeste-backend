# Contratos: unidades

Todo erro usa o mesmo JSON (`error`, `message`, `details`, `timestamp`, `path`, `requestId`). JSON ilegível ou corpo ausente retorna **400** `JSON_MALFORMADO`. Campos desconhecidos são ignorados. Rotas protegidas exigem `Authorization: Bearer <token>`.

## 1. Listar unidades ativas

**Finalidade:** Consultar a lista de unidades ativas da rede com paginação (RF-03).

**Método e rota:** `GET /unidades`

**Perfis:** Público.

**Parâmetros:**
- `page` (opcional, query, inteiro ≥ 1, padrão 1): número da página.
- `limit` (opcional, query, inteiro entre 1 e 50, padrão 10): quantidade por página.

**Request**

Sem corpo.

**Response**

```json
{
  "content": [
    {
      "id": 1,
      "nome": "Unidade Recife Matriz",
      "cidade": "Recife",
      "ativa": true
    }
  ],
  "page": 1,
  "limit": 10,
  "totalElements": 1,
  "totalPages": 1
}
```

**Status codes**

| Status | Quando |
|---|---|
| 200 | Unidades ativas listadas com sucesso. |
| 422 | `VALIDACAO_FALHOU`: parâmetros de paginação inválidos (ex.: `limit` > 50 ou `page` < 1). |

**Formato de erro**

```json
{
  "error": "VALIDACAO_FALHOU",
  "message": "Parâmetro 'limit' não pode exceder 50.",
  "details": [],
  "timestamp": "2026-12-25T12:00:00Z",
  "path": "/unidades",
  "requestId": "3f1c2a9e-7b4d-4c1a-9f2e-8d5b6a7c9e10"
}
```

## 2. Buscar unidade por ID

**Finalidade:** Consultar os detalhes de uma unidade ativa específica por seu identificador (RF-03).

**Método e rota:** `GET /unidades/{id}`

**Perfis:** Público.

**Parâmetros:** `id` (obrigatório, path, numérico).

**Request**

Sem corpo.

**Response**

```json
{
  "id": 1,
  "nome": "Unidade Recife Matriz",
  "cidade": "Recife",
  "ativa": true
}
```

**Status codes**

| Status | Quando |
|---|---|
| 200 | Unidade encontrada e ativa. |
| 404 | `RECURSO_NAO_ENCONTRADO`: unidade inexistente ou inativa. |

**Formato de erro**

```json
{
  "error": "RECURSO_NAO_ENCONTRADO",
  "message": "Unit não encontrado(a) com id 99.",
  "details": [],
  "timestamp": "2026-12-25T12:00:00Z",
  "path": "/unidades/99",
  "requestId": "3f1c2a9e-7b4d-4c1a-9f2e-8d5b6a7c9e10"
}
```

## 3. Cadastrar unidade

**Finalidade:** Cadastrar uma nova unidade no sistema (RF-03).

**Método e rota:** `POST /unidades`

**Perfis:** `ADMIN`.

**Parâmetros:** Nenhum. Corpo: `nome` (obrigatório, até 100 caracteres) e `cidade` (obrigatório, até 100 caracteres).

**Request**

```json
{
  "nome": "Unidade Olinda",
  "cidade": "Olinda"
}
```

**Response**

Headers: `Location: /unidades/2`

```json
{
  "id": 2,
  "nome": "Unidade Olinda",
  "cidade": "Olinda",
  "ativa": true
}
```

**Status codes**

| Status | Quando |
|---|---|
| 201 | Unidade criada com sucesso. Retorna o cabeçalho `Location`. |
| 401 | `NAO_AUTENTICADO`: token ausente, inválido ou expirado. |
| 403 | `ACESSO_NEGADO`: usuário autenticado não possui o perfil `ADMIN`. |
| 422 | `VALIDACAO_FALHOU`: campo obrigatório ausente ou com tamanho maior que 100 caracteres. |

**Formato de erro**

```json
{
  "error": "ACESSO_NEGADO",
  "message": "Acesso negado. Perfil não autorizado.",
  "details": [],
  "timestamp": "2026-12-25T12:00:00Z",
  "path": "/unidades",
  "requestId": "3f1c2a9e-7b4d-4c1a-9f2e-8d5b6a7c9e10"
}
```

## 4. Atualizar unidade

**Finalidade:** Atualizar parcialmente os dados ou o status de uma unidade (RF-03).

**Método e rota:** `PATCH /unidades/{id}`

**Perfis:** `ADMIN`.

**Parâmetros:** `id` (obrigatório, path, numérico). Corpo: `nome` (opcional, até 100), `cidade` (opcional, até 100) e `ativa` (opcional, booleano).

**Request**

```json
{
  "cidade": "Olinda Histórica",
  "ativa": false
}
```

**Response**

```json
{
  "id": 2,
  "nome": "Unidade Olinda",
  "cidade": "Olinda Histórica",
  "ativa": false
}
```

**Status codes**

| Status | Quando |
|---|---|
| 200 | Unidade atualizada com sucesso. |
| 401 | `NAO_AUTENTICADO`: token ausente, inválido ou expirado. |
| 403 | `ACESSO_NEGADO`: usuário autenticado não possui o perfil `ADMIN`. |
| 404 | `RECURSO_NAO_ENCONTRADO`: unidade inexistente. |
| 422 | `REGRA_NEGOCIO_VIOLADA`: nenhum campo informado para atualização. `VALIDACAO_FALHOU`: campo excedeu tamanho máximo. |

**Formato de erro**

```json
{
  "error": "REGRA_NEGOCIO_VIOLADA",
  "message": "Informe ao menos um campo para atualizar.",
  "details": [],
  "timestamp": "2026-12-25T12:00:00Z",
  "path": "/unidades/2",
  "requestId": "3f1c2a9e-7b4d-4c1a-9f2e-8d5b6a7c9e10"
}
```
