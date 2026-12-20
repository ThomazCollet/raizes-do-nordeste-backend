-- Seed de demonstração (apenas desenvolvimento / homologação local)
-- Requer V1..V9 aplicados previamente.

-- 1. Unidades (2 filiais)
INSERT INTO unidades (nome, cidade, ativa)
SELECT v.nome, v.cidade, v.ativa
FROM (
    VALUES
        ('Recife - Boa Viagem', 'Recife', TRUE),
        ('Fortaleza - Aldeota', 'Fortaleza', TRUE)
) AS v(nome, cidade, ativa)
WHERE NOT EXISTS (
    SELECT 1 FROM unidades u WHERE u.nome = v.nome
);

-- 2. Usuários por perfil (ADMIN, GERENTE, COZINHA, ATENDENTE, CLIENTE)
-- Regras: unidade_id obrigatório para ATENDENTE, COZINHA e GERENTE; NULL para ADMIN e CLIENTE.
INSERT INTO usuarios (nome, email, senha, perfil, unidade_id, ativo, criado_em)
SELECT
    v.nome,
    v.email,
    '$2a$10$e2QW.3zz53PKWiPAFzPYcOdi3jpXK1.I/nrwN9B8Z72WqK6rbzGke',
    v.perfil,
    CASE
        WHEN v.perfil IN ('ADMIN', 'CLIENTE') THEN NULL
        WHEN v.unidade_nome IS NOT NULL THEN (SELECT id FROM unidades WHERE nome = v.unidade_nome)
        ELSE NULL
    END,
    TRUE,
    TIMESTAMP '2026-01-01 00:05:00'
FROM (
    VALUES
        ('Administrador Matriz', 'admin@raizesdonordeste.local', 'ADMIN', NULL),
        ('Gerente Boa Viagem', 'gerente.boaviagem@raizesdonordeste.local', 'GERENTE', 'Recife - Boa Viagem'),
        ('Cozinha Boa Viagem', 'cozinha.boaviagem@raizesdonordeste.local', 'COZINHA', 'Recife - Boa Viagem'),
        ('Atendente Boa Viagem', 'atendente.boaviagem@raizesdonordeste.local', 'ATENDENTE', 'Recife - Boa Viagem'),
        ('Maria Cliente Demo', 'cliente.demo@raizesdonordeste.local', 'CLIENTE', NULL),
        ('Bruno Cliente Demo', 'cliente2.demo@raizesdonordeste.local', 'CLIENTE', NULL)
) AS v(nome, email, perfil, unidade_nome)
WHERE NOT EXISTS (
    SELECT 1 FROM usuarios u WHERE u.email = v.email
);

-- 3. Usuários de serviço do totem por unidade (perfil ATENDENTE)
INSERT INTO usuarios (nome, email, senha, perfil, unidade_id, ativo, criado_em)
SELECT
    'Totem Serviço - ' || u.nome,
    CASE
        WHEN u.nome = 'Recife - Boa Viagem' THEN 'totem.recife@raizesdonordeste.local'
        ELSE 'totem.fortaleza@raizesdonordeste.local'
    END,
    '$2a$10$e2QW.3zz53PKWiPAFzPYcOdi3jpXK1.I/nrwN9B8Z72WqK6rbzGke',
    'ATENDENTE',
    u.id,
    TRUE,
    TIMESTAMP '2026-01-01 00:10:00'
FROM unidades u
WHERE u.nome IN ('Recife - Boa Viagem', 'Fortaleza - Aldeota')
  AND NOT EXISTS (
      SELECT 1
      FROM usuarios usr
      WHERE usr.email = CASE
          WHEN u.nome = 'Recife - Boa Viagem' THEN 'totem.recife@raizesdonordeste.local'
          ELSE 'totem.fortaleza@raizesdonordeste.local'
      END
  );

-- 4. Produtos (incluindo sazonal com desconto)
INSERT INTO produtos (nome, descricao, preco_base, sazonal, percentual_desconto_sazonal, ativo)
SELECT v.nome, v.descricao, v.preco_base, v.sazonal, v.percentual_desconto_sazonal, v.ativo
FROM (
    VALUES
        ('Baião de Dois Tradicional', 'Arroz, feijão-verde, queijo coalho, carne de sol e manteiga de garrafa.', 38.90, FALSE, CAST(NULL AS DECIMAL(5,2)), TRUE),
        ('Escondidinho de Carne de Sol', 'Purê de macaxeira gratinado com carne de sol desfiada.', 42.00, FALSE, CAST(NULL AS DECIMAL(5,2)), TRUE),
        ('Cuscuz Junino Completo', 'Edição sazonal com queijo coalho, linguiça artesanal e nata.', 24.50, TRUE, CAST(15.00 AS DECIMAL(5,2)), TRUE),
        ('Suco de Cajá 400ml', 'Suco natural da fruta.', 11.00, FALSE, CAST(NULL AS DECIMAL(5,2)), TRUE)
) AS v(nome, descricao, preco_base, sazonal, percentual_desconto_sazonal, ativo)
WHERE NOT EXISTS (
    SELECT 1 FROM produtos p WHERE p.nome = v.nome
);

-- 5. Estoque inicial por unidade (estoque_unidades)
-- Diferenciação regional: Cuscuz Junino Completo inativo em Fortaleza; Suco de Cajá com saldo baixo (2) para teste 409.
INSERT INTO estoque_unidades (unidade_id, produto_id, quantidade_disponivel, ativo)
SELECT
    u.id,
    p.id,
    CASE
        WHEN u.nome = 'Fortaleza - Aldeota' AND p.nome = 'Cuscuz Junino Completo' THEN 0
        WHEN p.nome = 'Suco de Cajá 400ml' THEN 2
        ELSE 50
    END,
    CASE
        WHEN u.nome = 'Fortaleza - Aldeota' AND p.nome = 'Cuscuz Junino Completo' THEN FALSE
        ELSE TRUE
    END
FROM unidades u
CROSS JOIN produtos p
WHERE u.nome IN ('Recife - Boa Viagem', 'Fortaleza - Aldeota')
  AND NOT EXISTS (
      SELECT 1
      FROM estoque_unidades eu
      WHERE eu.unidade_id = u.id
        AND eu.produto_id = p.id
  );