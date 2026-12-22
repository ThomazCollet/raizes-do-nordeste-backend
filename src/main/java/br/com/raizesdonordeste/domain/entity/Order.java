package br.com.raizesdonordeste.domain.entity;

import br.com.raizesdonordeste.domain.enums.OrderChannel;
import br.com.raizesdonordeste.domain.enums.OrderStatus;
import br.com.raizesdonordeste.domain.enums.UserRole;
import br.com.raizesdonordeste.domain.exception.BusinessRuleException;
import br.com.raizesdonordeste.domain.exception.InvalidStatusTransitionException;
import br.com.raizesdonordeste.domain.exception.OperationNotAllowedException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Entity
@Table(name = "pedidos")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Order {

    private static final int CURRENCY_SCALE = 2;

    private record StatusTransition(OrderStatus from, OrderStatus to) {}

    private static final Map<StatusTransition, Set<UserRole>> ALLOWED_TRANSITIONS_BY_ROLE;

    static {
        Map<StatusTransition, Set<UserRole>> map = new HashMap<>();
        map.put(new StatusTransition(OrderStatus.AGUARDANDO_PAGAMENTO, OrderStatus.CANCELADO),
                EnumSet.of(UserRole.CLIENTE, UserRole.ATENDENTE, UserRole.GERENTE, UserRole.ADMIN));
        map.put(new StatusTransition(OrderStatus.PAGO, OrderStatus.COZINHA),
                EnumSet.of(UserRole.COZINHA));
        map.put(new StatusTransition(OrderStatus.COZINHA, OrderStatus.PRONTO),
                EnumSet.of(UserRole.COZINHA));
        map.put(new StatusTransition(OrderStatus.PRONTO, OrderStatus.ENTREGUE),
                EnumSet.of(UserRole.ATENDENTE));
        map.put(new StatusTransition(OrderStatus.PAGO, OrderStatus.CANCELADO),
                EnumSet.of(UserRole.GERENTE, UserRole.ADMIN));
        map.put(new StatusTransition(OrderStatus.COZINHA, OrderStatus.CANCELADO),
                EnumSet.of(UserRole.GERENTE, UserRole.ADMIN));
        ALLOWED_TRANSITIONS_BY_ROLE = Collections.unmodifiableMap(map);
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cliente_id", nullable = false)
    private User client;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "unidade_id", nullable = false)
    private Unit unit;

    @Enumerated(EnumType.STRING)
    @Column(name = "canal_pedido", nullable = false, length = 10)
    private OrderChannel channel;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 25)
    private OrderStatus status;

    @Column(name = "valor_total", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "desconto", nullable = false, precision = 10, scale = 2)
    private BigDecimal discount;

    @Column(name = "expira_em")
    private Instant expiresAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "atualizado_em", nullable = false)
    private Instant updatedAt;

    public static Order create(User client, Unit unit, OrderChannel channel, Instant expiresAt) {
        if (client == null) {
            throw new BusinessRuleException("O cliente é obrigatório para registrar o pedido.");
        }
        if (unit == null) {
            throw new BusinessRuleException("A unidade é obrigatória para registrar o pedido.");
        }
        if (channel == null) {
            throw new BusinessRuleException("O canal do pedido é obrigatório.");
        }

        Order order = new Order();
        order.client = client;
        order.unit = unit;
        order.channel = channel;
        order.status = OrderStatus.AGUARDANDO_PAGAMENTO;
        order.totalAmount = BigDecimal.ZERO.setScale(CURRENCY_SCALE, RoundingMode.HALF_UP);
        order.discount = BigDecimal.ZERO.setScale(CURRENCY_SCALE, RoundingMode.HALF_UP);
        order.expiresAt = expiresAt;
        return order;
    }

    /**
     * Adiciona um item ao pedido congelando o preço base e abatendo desconto sazonal se houver.
     *
     * @param product produto do catálogo a ser adicionado
     * @param quantity quantidade solicitada (deve ser >= 1)
     */
    public void addItem(Product product, int quantity) {
        if (product == null) {
            throw new BusinessRuleException("O produto é obrigatório para compor o item do pedido.");
        }
        if (quantity < 1) {
            throw new BusinessRuleException("A quantidade do item deve ser no mínimo 1.");
        }

        boolean alreadyExists = this.items.stream()
                .anyMatch(item -> item.getProduct().equals(product)
                        || (product.getId() != null && product.getId().equals(item.getProduct().getId())));
        if (alreadyExists) {
            throw new BusinessRuleException("O produto " + product.getName() + " já consta neste pedido.");
        }

        BigDecimal unitPrice = product.getBasePrice();
        BigDecimal itemSubtotal = unitPrice.multiply(BigDecimal.valueOf(quantity)).setScale(CURRENCY_SCALE, RoundingMode.HALF_UP);
        BigDecimal itemDiscount = product.discountFor(itemSubtotal);

        this.discount = this.discount.add(itemDiscount);

        OrderItem orderItem = new OrderItem(this, product, quantity, unitPrice);
        this.items.add(orderItem);

        calculateTotal();
    }

    /**
     * Recalcula o total líquido final do pedido considerando a soma dos subtotais e os descontos acumulados.
     *
     * @return valor total final líquido calculado
     */
    public BigDecimal calculateTotal() {
        BigDecimal sum = this.items.stream()
                .map(OrderItem::subtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal effectiveDiscount = this.discount != null ? this.discount : BigDecimal.ZERO;
        BigDecimal netTotal = sum.subtract(effectiveDiscount);

        if (netTotal.compareTo(BigDecimal.ZERO) < 0) {
            netTotal = BigDecimal.ZERO;
        }

        this.totalAmount = netTotal.setScale(CURRENCY_SCALE, RoundingMode.HALF_UP);
        return this.totalAmount;
    }

    /**
     * Altera o status do pedido validando a máquina de estados e o perfil RBAC que disparou a transição.
     *
     * @param next próximo status pretendido
     * @param role papel de autorização do usuário executor
     */
    public void changeStatus(OrderStatus next, UserRole role) {
        if (next == null || !this.status.canTransitionTo(next)) {
            throw new InvalidStatusTransitionException(this.status, next);
        }

        Set<UserRole> authorizedRoles = ALLOWED_TRANSITIONS_BY_ROLE.get(new StatusTransition(this.status, next));
        if (role == null || authorizedRoles == null || !authorizedRoles.contains(role)) {
            throw new OperationNotAllowedException(
                    String.format("Perfil %s não autorizado a transicionar pedido de %s para %s.", role, this.status, next)
            );
        }

        this.status = next;
    }

    /**
     * Cancela o pedido delegando para o controle de perfil da transição de status.
     *
     * @param role perfil solicitante do cancelamento
     */
    public void cancel(UserRole role) {
        changeStatus(OrderStatus.CANCELADO, role);
    }

    /**
     * Marca o pedido como PAGO a partir de ação do sistema após retorno positivo do gateway.
     */
    public void markAsPaid() {
        if (!this.status.canTransitionTo(OrderStatus.PAGO)) {
            throw new InvalidStatusTransitionException(this.status, OrderStatus.PAGO);
        }
        this.status = OrderStatus.PAGO;
    }

    /**
     * Marca o pedido como PAGAMENTO_RECUSADO a partir de ação do sistema após recusa do gateway.
     */
    public void markPaymentRefused() {
        if (!this.status.canTransitionTo(OrderStatus.PAGAMENTO_RECUSADO)) {
            throw new InvalidStatusTransitionException(this.status, OrderStatus.PAGAMENTO_RECUSADO);
        }
        this.status = OrderStatus.PAGAMENTO_RECUSADO;
    }

    /**
     * Verifica se o pedido atende aos critérios temporais para expiração automática por timeout de pagamento.
     *
     * @param now instante de referência em UTC
     * @return true se o pedido estiver aguardando pagamento e com prazo de expiração atingido
     */
    public boolean isExpired(Instant now) {
        return this.status == OrderStatus.AGUARDANDO_PAGAMENTO
                && this.expiresAt != null
                && now != null
                && !now.isBefore(this.expiresAt);
    }

    /**
     * Executa a expiração do pedido como ação automática do sistema, transicionando para CANCELADO.
     *
     * @param now instante em UTC da verificação
     */
    public void expire(Instant now) {
        if (!isExpired(now)) {
            throw new BusinessRuleException("O pedido não atende aos requisitos para expiração automática.");
        }
        this.status = OrderStatus.CANCELADO;
    }

    public List<OrderItem> getItems() {
        return Collections.unmodifiableList(this.items);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Order other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
