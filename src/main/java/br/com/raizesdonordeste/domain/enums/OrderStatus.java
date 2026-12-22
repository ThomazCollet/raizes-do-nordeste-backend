package br.com.raizesdonordeste.domain.enums;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public enum OrderStatus {
    AGUARDANDO_PAGAMENTO,
    PAGO,
    COZINHA,
    PRONTO,
    ENTREGUE,
    CANCELADO,
    PAGAMENTO_RECUSADO;

    private static final Map<OrderStatus, Set<OrderStatus>> VALID_TRANSITIONS;

    static {
        Map<OrderStatus, Set<OrderStatus>> map = new EnumMap<>(OrderStatus.class);
        map.put(AGUARDANDO_PAGAMENTO, EnumSet.of(PAGO, PAGAMENTO_RECUSADO, CANCELADO));
        map.put(PAGO, EnumSet.of(COZINHA, CANCELADO));
        map.put(COZINHA, EnumSet.of(PRONTO, CANCELADO));
        map.put(PRONTO, EnumSet.of(ENTREGUE));
        VALID_TRANSITIONS = Collections.unmodifiableMap(map);
    }

    public boolean canTransitionTo(OrderStatus next) {
        if (next == null) {
            return false;
        }
        Set<OrderStatus> allowed = VALID_TRANSITIONS.get(this);
        return allowed != null && allowed.contains(next);
    }

    public boolean isFinal() {
        return this == ENTREGUE || this == CANCELADO || this == PAGAMENTO_RECUSADO;
    }
}
