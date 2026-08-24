package dio.budgeting.infrastructure.http.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import dio.budgeting.infrastructure.ai.AssistantResult;
import java.util.Base64;
import java.util.List;

/**
 * Resposta do assistente.
 *
 * <p>Expor {@code toolsUsed} não é enfeite: é o que deixa visível, em cada chamada,
 * qual função real a IA executou — o ponto central do desafio.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AssistantResponse(
        String userMessage,
        String answer,
        List<String> toolsUsed,
        long durationMs,
        String audioBase64) {

    public static AssistantResponse from(AssistantResult result) {
        return new AssistantResponse(
                result.userMessage(),
                result.answer(),
                result.toolsUsed(),
                result.durationMs(),
                result.audio() == null ? null : Base64.getEncoder().encodeToString(result.audio()));
    }
}
