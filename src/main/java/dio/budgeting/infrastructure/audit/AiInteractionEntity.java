package dio.budgeting.infrastructure.audit;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * <b>Melhoria (auditoria):</b> uma linha por interação com o assistente.
 *
 * <p>Sem isso, o que a IA fez com o dinheiro de alguém fica invisível: existe a
 * transação gravada, mas não o comando que a originou. Aqui ficam a transcrição,
 * a resposta, as ferramentas acionadas, a duração e o status — o suficiente para
 * reconstruir o que aconteceu quando a resposta sair errada.
 */
@Entity
@Table(name = "ai_interactions")
public class AiInteractionEntity {

    @Id
    @Column(length = 36, nullable = false)
    private String id;

    /** TEXT quando o comando chegou escrito, VOICE quando veio de áudio. */
    @Column(nullable = false, length = 10)
    private String channel;

    @Lob
    @Column(name = "user_message")
    private String userMessage;

    @Lob
    @Column(name = "assistant_answer")
    private String assistantAnswer;

    @Column(name = "tools_used", length = 500)
    private String toolsUsed;

    @Column(nullable = false, length = 10)
    private String status;

    @Column(name = "error_message", length = 500)
    private String errorMessage;

    @Column(name = "duration_ms", nullable = false)
    private long durationMs;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected AiInteractionEntity() {
        // exigido pelo JPA
    }

    private AiInteractionEntity(String channel, String userMessage, String assistantAnswer,
                                String toolsUsed, String status, String errorMessage, long durationMs) {
        this.id = UUID.randomUUID().toString();
        this.channel = channel;
        this.userMessage = userMessage;
        this.assistantAnswer = assistantAnswer;
        this.toolsUsed = toolsUsed;
        this.status = status;
        this.errorMessage = errorMessage;
        this.durationMs = durationMs;
        this.createdAt = Instant.now();
    }

    public static AiInteractionEntity success(String channel, String userMessage, String answer,
                                              String toolsUsed, long durationMs) {
        return new AiInteractionEntity(channel, userMessage, answer, toolsUsed, "OK", null, durationMs);
    }

    public static AiInteractionEntity failure(String channel, String userMessage,
                                              String errorMessage, long durationMs) {
        return new AiInteractionEntity(channel, userMessage, null, null, "ERROR",
                truncate(errorMessage), durationMs);
    }

    private static String truncate(String value) {
        if (value == null) {
            return null;
        }
        return value.length() <= 500 ? value : value.substring(0, 497) + "...";
    }

    public String getId() {
        return id;
    }

    public String getChannel() {
        return channel;
    }

    public String getUserMessage() {
        return userMessage;
    }

    public String getAssistantAnswer() {
        return assistantAnswer;
    }

    public String getToolsUsed() {
        return toolsUsed;
    }

    public String getStatus() {
        return status;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public long getDurationMs() {
        return durationMs;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
