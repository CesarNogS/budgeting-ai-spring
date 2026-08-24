package dio.budgeting.infrastructure.ai;

import java.util.List;

/**
 * Resultado de uma interação com o assistente.
 *
 * @param userMessage o que a pessoa disse (transcrição, quando veio de áudio)
 * @param answer      resposta final em texto
 * @param toolsUsed   ferramentas que o modelo acionou de fato
 * @param durationMs  tempo total da interação
 * @param audio       resposta em MP3, ou {@code null} quando o áudio não foi pedido
 */
public record AssistantResult(
        String userMessage,
        String answer,
        List<String> toolsUsed,
        long durationMs,
        byte[] audio) {
}
