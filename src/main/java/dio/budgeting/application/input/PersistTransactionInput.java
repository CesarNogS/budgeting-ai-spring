package dio.budgeting.application.input;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Dados de entrada para registrar uma transação, vindos do REST ou do tool calling. */
public record PersistTransactionInput(
        String description,
        BigDecimal amount,
        String category,
        LocalDate occurredOn) {
}
