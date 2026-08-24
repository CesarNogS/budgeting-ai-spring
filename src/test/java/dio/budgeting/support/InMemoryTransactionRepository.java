package dio.budgeting.support;

import dio.budgeting.domain.Category;
import dio.budgeting.domain.Transaction;
import dio.budgeting.domain.TransactionRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Repositório em memória para os testes.
 *
 * <p>Ele só existe porque o domínio depende de uma interface, e não do JPA: os casos
 * de uso rodam sem banco, sem Spring e em milissegundos.
 */
public class InMemoryTransactionRepository implements TransactionRepository {

    private final List<Transaction> transactions = new ArrayList<>();

    @Override
    public Transaction save(Transaction transaction) {
        transactions.add(transaction);
        return transaction;
    }

    @Override
    public List<Transaction> findByCategory(Category category) {
        return transactions.stream().filter(t -> t.category() == category).toList();
    }

    @Override
    public List<Transaction> findByPeriod(LocalDate start, LocalDate end) {
        return transactions.stream()
                .filter(t -> !t.occurredOn().isBefore(start) && !t.occurredOn().isAfter(end))
                .toList();
    }

    @Override
    public List<Transaction> findAll() {
        return List.copyOf(transactions);
    }

    public int size() {
        return transactions.size();
    }
}
