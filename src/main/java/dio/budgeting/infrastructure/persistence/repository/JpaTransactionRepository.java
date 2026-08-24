package dio.budgeting.infrastructure.persistence.repository;

import dio.budgeting.domain.Category;
import dio.budgeting.domain.Transaction;
import dio.budgeting.domain.TransactionRepository;
import dio.budgeting.infrastructure.persistence.entity.TransactionEntity;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Repository;

/** Adaptador que liga a porta do domínio ao Spring Data JPA. */
@Repository
public class JpaTransactionRepository implements TransactionRepository {

    private final TransactionEntityRepository repository;

    public JpaTransactionRepository(TransactionEntityRepository repository) {
        this.repository = repository;
    }

    @Override
    public Transaction save(Transaction transaction) {
        return repository.save(TransactionEntity.from(transaction)).toDomain();
    }

    @Override
    public List<Transaction> findByCategory(Category category) {
        return repository.findByCategory(category).stream().map(TransactionEntity::toDomain).toList();
    }

    @Override
    public List<Transaction> findByPeriod(LocalDate start, LocalDate end) {
        return repository.findByOccurredOnBetween(start, end).stream().map(TransactionEntity::toDomain).toList();
    }

    @Override
    public List<Transaction> findAll() {
        return repository.findAll().stream().map(TransactionEntity::toDomain).toList();
    }
}
