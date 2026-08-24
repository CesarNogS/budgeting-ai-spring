package dio.budgeting.application;

import dio.budgeting.application.output.PeriodTotalOutput;
import dio.budgeting.domain.Transaction;
import dio.budgeting.domain.TransactionRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * <b>Melhoria:</b> total gasto em um intervalo de datas.
 *
 * <p>Responde à pergunta mais frequente de quem controla orçamento — "quanto eu
 * gastei nesse período?" — sem que o modelo precise somar valores por conta própria,
 * o que é justamente onde um LLM erra.
 */
@Service
public class TotalSpentInPeriodUseCase {

    private final TransactionRepository repository;

    public TotalSpentInPeriodUseCase(TransactionRepository repository) {
        this.repository = repository;
    }

    public PeriodTotalOutput execute(LocalDate start, LocalDate end) {
        List<Transaction> transactions = repository.findByPeriod(start, end);

        BigDecimal total = transactions.stream()
                .map(Transaction::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal average = transactions.isEmpty()
                ? BigDecimal.ZERO.setScale(2)
                : total.divide(BigDecimal.valueOf(transactions.size()), 2, RoundingMode.HALF_UP);

        return new PeriodTotalOutput(start, end, total, transactions.size(), average);
    }
}
