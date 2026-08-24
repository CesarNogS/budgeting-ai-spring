package dio.budgeting.domain;

import java.time.LocalDate;
import java.util.List;

/**
 * Contrato de persistência do domínio (porta).
 *
 * <p>O domínio não sabe que existe JPA: quem implementa é o adaptador em
 * {@code infrastructure.persistence}. Isso é o que permite testar os casos de uso
 * com um repositório em memória, sem banco e sem Spring.
 */
public interface TransactionRepository {

    Transaction save(Transaction transaction);

    List<Transaction> findByCategory(Category category);

    List<Transaction> findByPeriod(LocalDate start, LocalDate end);

    List<Transaction> findAll();
}
