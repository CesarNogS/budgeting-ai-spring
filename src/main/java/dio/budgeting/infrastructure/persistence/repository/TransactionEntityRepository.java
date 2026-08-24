package dio.budgeting.infrastructure.persistence.repository;

import dio.budgeting.domain.Category;
import dio.budgeting.infrastructure.persistence.entity.TransactionEntity;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Repositório Spring Data — detalhe de infraestrutura, invisível para o domínio. */
public interface TransactionEntityRepository extends JpaRepository<TransactionEntity, String> {

    List<TransactionEntity> findByCategory(Category category);

    List<TransactionEntity> findByOccurredOnBetween(LocalDate start, LocalDate end);
}
