-- Índices para Chaves Estrangeiras (FKs)
CREATE INDEX idx_usuarios_unidade_id ON usuarios (unidade_id);

CREATE INDEX idx_estoque_unidades_unidade_id ON estoque_unidades (unidade_id);
CREATE INDEX idx_estoque_unidades_produto_id ON estoque_unidades (produto_id);

CREATE INDEX idx_pedidos_cliente_id ON pedidos (cliente_id);
CREATE INDEX idx_pedidos_unidade_id ON pedidos (unidade_id);

CREATE INDEX idx_itens_pedido_pedido_id ON itens_pedido (pedido_id);
CREATE INDEX idx_itens_pedido_produto_id ON itens_pedido (produto_id);

CREATE INDEX idx_movimentacoes_estoque_estoque_unidade_id ON movimentacoes_estoque (estoque_unidade_id);
CREATE INDEX idx_movimentacoes_estoque_pedido_id ON movimentacoes_estoque (pedido_id);
CREATE INDEX idx_movimentacoes_estoque_usuario_id ON movimentacoes_estoque (usuario_id);

CREATE INDEX idx_pagamentos_pedido_id ON pagamentos (pedido_id);

CREATE INDEX idx_consentimentos_usuario_id ON consentimentos (usuario_id);

CREATE INDEX idx_fidelidades_cliente_id ON fidelidades (cliente_id);

CREATE INDEX idx_fidelidade_movimentacoes_fidelidade_id ON fidelidade_movimentacoes (fidelidade_id);
CREATE INDEX idx_fidelidade_movimentacoes_pedido_id ON fidelidade_movimentacoes (pedido_id);

CREATE INDEX idx_auditoria_usuario_id ON auditoria (usuario_id);
CREATE INDEX idx_auditoria_unidade_id ON auditoria (unidade_id);

-- Índices de Filtro e Busca
CREATE INDEX idx_pedidos_unidade_status ON pedidos (unidade_id, status);
CREATE INDEX idx_pedidos_canal_pedido ON pedidos (canal_pedido);
CREATE INDEX idx_pedidos_status_expira_em ON pedidos (status, expira_em);
CREATE INDEX idx_auditoria_unidade_criado_em ON auditoria (unidade_id, criado_em);
