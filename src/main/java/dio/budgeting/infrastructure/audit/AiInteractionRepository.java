package dio.budgeting.infrastructure.audit;

import java.util.List;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AiInteractionRepository extends JpaRepository<AiInteractionEntity, String> {

    List<AiInteractionEntity> findAllByOrderByCreatedAtDesc(Limit limit);
}
