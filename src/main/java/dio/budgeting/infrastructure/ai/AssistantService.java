package dio.budgeting.infrastructure.ai;

import dio.budgeting.infrastructure.audit.AuditRecorder;
import java.util.List;
import org.springframework.ai.audio.transcription.TranscriptionModel;
import org.springframework.ai.audio.tts.TextToSpeechModel;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

/**
 * Orquestra o fluxo completo do assistente.
 *
 * <p>Áudio → transcrição → modelo escolhe e executa uma ferramenta → resposta em
 * texto → síntese de voz. Cada etapa é de um componente do Spring AI; o que este
 * serviço faz é a costura, a medição do tempo e o registro da auditoria.
 *
 * <p><b>Melhoria:</b> o canal de texto usa exatamente o mesmo caminho do canal de
 * voz, pulando só transcrição e síntese. Isso permite testar e demonstrar o tool
 * calling sem gravar áudio e sem gastar duas chamadas extras de API.
 */
@Service
public class AssistantService {

    private static final String CHANNEL_TEXT = "TEXT";
    private static final String CHANNEL_VOICE = "VOICE";

    private final ChatClient chatClient;
    private final TranscriptionModel transcriptionModel;
    private final TextToSpeechModel textToSpeechModel;
    private final ToolInvocationTracker tracker;
    private final AuditRecorder audit;

    public AssistantService(ChatClient budgetingChatClient,
                            TranscriptionModel transcriptionModel,
                            TextToSpeechModel textToSpeechModel,
                            ToolInvocationTracker tracker,
                            AuditRecorder audit) {
        this.chatClient = budgetingChatClient;
        this.transcriptionModel = transcriptionModel;
        this.textToSpeechModel = textToSpeechModel;
        this.tracker = tracker;
        this.audit = audit;
    }

    /** Comando escrito: sem transcrição, com áudio de resposta opcional. */
    public AssistantResult handleText(String message, boolean withAudio) {
        return process(CHANNEL_TEXT, message, withAudio, System.currentTimeMillis());
    }

    /** Comando falado: transcreve o áudio e segue o mesmo fluxo do texto. */
    public AssistantResult handleVoice(Resource audio, boolean withAudio) {
        long startedAt = System.currentTimeMillis();

        String transcript;
        try {
            transcript = transcriptionModel.transcribe(audio);
        } catch (RuntimeException e) {
            audit.recordFailure(CHANNEL_VOICE, null, "Falha na transcrição: " + e.getMessage(),
                    System.currentTimeMillis() - startedAt);
            throw new AssistantException("Não foi possível transcrever o áudio enviado.", e);
        }

        return process(CHANNEL_VOICE, transcript, withAudio, startedAt);
    }

    private AssistantResult process(String channel, String message, boolean withAudio, long startedAt) {
        tracker.start();
        try {
            String answer = chatClient.prompt().user(message).call().content();
            List<String> toolsUsed = tracker.collect();

            byte[] audio = withAudio ? textToSpeechModel.call(answer) : null;
            long duration = System.currentTimeMillis() - startedAt;

            audit.recordSuccess(channel, message, answer, toolsUsed, duration);
            return new AssistantResult(message, answer, toolsUsed, duration, audio);

        } catch (RuntimeException e) {
            tracker.collect(); // limpa a thread mesmo em caso de erro
            audit.recordFailure(channel, message, e.getMessage(), System.currentTimeMillis() - startedAt);
            throw new AssistantException("O assistente não conseguiu processar o comando.", e);
        }
    }
}
