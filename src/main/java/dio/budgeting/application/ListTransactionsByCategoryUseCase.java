package dio.budgeting.application;

import dio.budgeting.application.output.TransactionOutput;
import dio.budgeting.domain.Category;
import dio.budgeting.domain.TransactionRepository;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;

/** Lista as transações de uma categoria, da mais recente para a mais antiga. */
@Service
public class ListTransactionsByCategoryUseCase {

    private final TransactionRepository repository;

    public ListTransactionsByCategoryUseCase(TransactionRepository repository) {
        this.repository = repository;
    }

    public List<TransactionOutput> execute(String category) {
        return repository.findByCategory(Category.from(category)).stream()
                .sorted(Comparator.comparing(transaction -> transaction.occurredOn(), Comparator.reverseOrder()))
                .map(TransactionOutput::from)
                .toList();
    }
}
