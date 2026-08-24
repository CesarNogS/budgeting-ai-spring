package dio.budgeting.application.output;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Total gasto em um intervalo de datas, com média por transação. */
public record PeriodTotalOutput(
        LocalDate start,
        LocalDate end,
        BigDecimal total,
        long transactions,
        BigDecimal average) {
}
