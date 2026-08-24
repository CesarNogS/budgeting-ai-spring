package dio.budgeting.application.output;

import java.math.BigDecimal;

/**
 * Linha do resumo por categoria: quanto foi gasto, em quantas transações e qual a
 * fatia do total do período.
 */
public record CategorySummaryOutput(
        String category,
        BigDecimal total,
        long transactions,
        BigDecimal percentageOfPeriod) {
}
