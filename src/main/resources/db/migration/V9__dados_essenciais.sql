-- Dados essenciais do sistema (obrigatório em qualquer ambiente)
-- Cliente genérico para pedidos anônimos de totem/balcão (Decisão 4)

INSERT INTO usuarios (
    nome,
    email,
    senha,
    perfil,
    unidade_id,
    ativo,
    criado_em
)
SELECT
    'Cliente Anônimo Sistema',
    'cliente.anonimo@raizesdonordeste.local',
    '$2a$10$4nXiB/0QThE/ojhQIhng9OoPyygMS2P3fK7HdiYgH4zPEc.AoCglu', -- Hash BCrypt de senha aleatória descartada; conta bloqueada (ativo = FALSE) sem fluxo de login
    'CLIENTE',
    NULL,
    FALSE,
    TIMESTAMP '2026-01-01 00:00:00'
WHERE NOT EXISTS (
    SELECT 1
    FROM usuarios
    WHERE email = 'cliente.anonimo@raizesdonordeste.local'
);