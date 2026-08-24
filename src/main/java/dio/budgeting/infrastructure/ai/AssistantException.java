package dio.budgeting.infrastructure.ai;

/** Falha ao falar com o provedor de IA (transcrição, chat ou síntese de voz). */
public class AssistantException extends RuntimeException {

    public AssistantException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
