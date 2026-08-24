package dio.budgeting.infrastructure.audit;

import java.util.List;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;

/** Grava e consulta o histórico de interações com o assistente. */
@Service
public class AuditRecorder {

    private final AiInteractionRepository repository;

    public AuditRecorder(AiInteractionRepository repository) {
        this.repository = repository;
    }

    public void recordSuccess(String channel, String userMessage, String answer,
                              List<String> tools, long durationMs) {
        repository.save(AiInteractionEntity.success(
                channel, userMessage, answer, String.join(", ", tools), durationMs));
    }

    public void recordFailure(String channel, String userMessage, String errorMessage, long durationMs) {
        repository.save(AiInteractionEntity.failure(channel, userMessage, errorMessage, durationMs));
    }

    public List<AiInteractionEntity> recent(int limit) {
        return repository.findAllByOrderByCreatedAtDesc(Limit.of(limit));
    }
}
