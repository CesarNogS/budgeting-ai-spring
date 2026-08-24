package dio.budgeting.application;

import dio.budgeting.application.output.CategorySummaryOutput;
import dio.budgeting.domain.Category;
import dio.budgeting.domain.Transaction;
import dio.budgeting.domain.TransactionRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/**
 * <b>Melhoria:</b> resumo de gastos agrupado por categoria dentro de um período.
 *
 * <p>O projeto base só listava transações de uma categoria. Aqui a pergunta que o
 * assistente passa a responder é "com o que eu mais gastei este mês?" — devolvendo
 * total, quantidade e participação percentual de cada categoria, em ordem
 * decrescente de gasto.
 */
@Service
public class SummarizeByCategoryUseCase {

    private final TransactionRepository repository;

    public SummarizeByCategoryUseCase(TransactionRepository repository) {
        this.repository = repository;
    }

    public List<CategorySummaryOutput> execute(LocalDate start, LocalDate end) {
        List<Transaction> transactions = repository.findByPeriod(start, end);

        BigDecimal periodTotal = transactions.stream()
                .map(Transaction::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<Category, List<Transaction>> byCategory = transactions.stream()
                .collect(Collectors.groupingBy(Transaction::category));

        return byCategory.entrySet().stream()
                .map(entry -> toSummary(entry.getKey(), entry.getValue(), periodTotal))
                .sorted(Comparator.comparing(CategorySummaryOutput::total).reversed())
                .toList();
    }

    private CategorySummaryOutput toSummary(Category category, List<Transaction> transactions, BigDecimal periodTotal) {
        BigDecimal total = transactions.stream()
                .map(Transaction::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal percentage = periodTotal.signum() == 0
                ? BigDecimal.ZERO.setScale(2)
                : total.multiply(BigDecimal.valueOf(100)).divide(periodTotal, 2, RoundingMode.HALF_UP);

        return new CategorySummaryOutput(category.name(), total, transactions.size(), percentage);
    }
}
