package dio.budgeting.application.output;

import dio.budgeting.domain.Transaction;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Transação em formato de saída — é o que a API devolve e o que o modelo lê. */
public record TransactionOutput(
        String id,
        String description,
        BigDecimal amount,
        String category,
        LocalDate occurredOn) {

    public static TransactionOutput from(Transaction transaction) {
        return new TransactionOutput(
                transaction.id().toString(),
                transaction.description(),
                transaction.amount(),
                transaction.category().name(),
                transaction.occurredOn());
    }
}
