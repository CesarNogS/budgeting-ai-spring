package dio.budgeting.infrastructure.http.response;

import dio.budgeting.infrastructure.audit.AiInteractionEntity;
import java.time.Instant;

/** Linha do histórico de interações com o assistente. */
public record AuditResponse(
        String id,
        String channel,
        String userMessage,
        String assistantAnswer,
        String toolsUsed,
        String status,
        String errorMessage,
        long durationMs,
        Instant createdAt) {

    public static AuditResponse from(AiInteractionEntity entity) {
        return new AuditResponse(
                entity.getId(),
                entity.getChannel(),
                entity.getUserMessage(),
                entity.getAssistantAnswer(),
                entity.getToolsUsed(),
                entity.getStatus(),
                entity.getErrorMessage(),
                entity.getDurationMs(),
                entity.getCreatedAt());
    }
}
