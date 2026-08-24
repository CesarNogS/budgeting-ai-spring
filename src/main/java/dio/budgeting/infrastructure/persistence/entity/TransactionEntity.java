package dio.budgeting.infrastructure.persistence.entity;

import dio.budgeting.domain.Category;
import dio.budgeting.domain.Transaction;
import dio.budgeting.domain.TransactionId;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Espelho da transação no banco.
 *
 * <p>É intencionalmente separada do {@code record Transaction} do domínio: a entidade
 * precisa de construtor vazio e campos mutáveis para o Hibernate, e o domínio não
 * deve carregar essa bagagem.
 */
@Entity
@Table(name = "transactions")
public class TransactionEntity {

    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @Column(nullable = false, length = 120)
    private String description;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Category category;

    @Column(name = "occurred_on", nullable = false)
    private LocalDate occurredOn;

    @Column(name = "registered_at", nullable = false)
    private Instant registeredAt;

    protected TransactionEntity() {
        // exigido pelo JPA
    }

    public static TransactionEntity from(Transaction transaction) {
        TransactionEntity entity = new TransactionEntity();
        entity.id = transaction.id().toString();
        entity.description = transaction.description();
        entity.amount = transaction.amount();
        entity.category = transaction.category();
        entity.occurredOn = transaction.occurredOn();
        entity.registeredAt = transaction.registeredAt();
        return entity;
    }

    public Transaction toDomain() {
        return new Transaction(TransactionId.of(id), description, amount, category, occurredOn, registeredAt);
    }

    public String getId() {
        return id;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public Category getCategory() {
        return category;
    }

    public LocalDate getOccurredOn() {
        return occurredOn;
    }

    public Instant getRegisteredAt() {
        return registeredAt;
    }
}
