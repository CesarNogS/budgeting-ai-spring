package dio.budgeting.infrastructure.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dio.budgeting.infrastructure.audit.AuditRecorder;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.ai.audio.transcription.TranscriptionModel;
import org.springframework.ai.audio.tts.TextToSpeechModel;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;

/**
 * Fluxo principal do assistente testado com os modelos de IA dublados.
 *
 * <p>É o que permite verificar a orquestração — transcrição, chat, síntese e
 * auditoria, nessa ordem — sem chave de API e sem chamada de rede.
 */
class AssistantServiceTest {

    private static final byte[] MP3 = {1, 2, 3};

    private ChatClient chatClient;
    private ChatClient.ChatClientRequestSpec requestSpec;
    private ChatClient.CallResponseSpec responseSpec;
    private TranscriptionModel transcriptionModel;
    private TextToSpeechModel textToSpeechModel;
    private AuditRecorder audit;
    private AssistantService service;

    @BeforeEach
    void setUp() {
        chatClient = mock(ChatClient.class);
        requestSpec = mock(ChatClient.ChatClientRequestSpec.class);
        responseSpec = mock(ChatClient.CallResponseSpec.class);
        transcriptionModel = mock(TranscriptionModel.class);
        textToSpeechModel = mock(TextToSpeechModel.class);
        audit = mock(AuditRecorder.class);

        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.user(anyString())).thenReturn(requestSpec);
        when(requestSpec.call()).thenReturn(responseSpec);

        service = new AssistantService(chatClient, transcriptionModel, textToSpeechModel,
                new ToolInvocationTracker(), audit);
    }

    @Test
    @DisplayName("comando de voz percorre transcrição, chat e síntese, e é auditado")
    void fluxoDeVoz() {
        Resource audio = new ByteArrayResource("audio".getBytes());
        when(transcriptionModel.transcribe(any(Resource.class))).thenReturn("gastei 45 reais no mercado");
        when(responseSpec.content()).thenReturn("Registrei quarenta e cinco reais em alimentação.");
        when(textToSpeechModel.call(anyString())).thenReturn(MP3);

        AssistantResult resultado = service.handleVoice(audio, true);

        assertThat(resultado.userMessage()).isEqualTo("gastei 45 reais no mercado");
        assertThat(resultado.answer()).isEqualTo("Registrei quarenta e cinco reais em alimentação.");
        assertThat(resultado.audio()).isEqualTo(MP3);
        assertThat(resultado.durationMs()).isGreaterThanOrEqualTo(0);

        verify(transcriptionModel).transcribe(any(Resource.class));
        verify(textToSpeechModel).call(anyString());
        verify(audit).recordSuccess(eq("VOICE"), eq("gastei 45 reais no mercado"), anyString(),
                any(), anyLong());
    }

    @Test
    @DisplayName("comando de texto pula transcrição e não gera áudio quando não é pedido")
    void fluxoDeTextoSemAudio() {
        when(responseSpec.content()).thenReturn("Você gastou cento e cinquenta reais este mês.");

        AssistantResult resultado = service.handleText("quanto gastei este mês?", false);

        assertThat(resultado.answer()).isEqualTo("Você gastou cento e cinquenta reais este mês.");
        assertThat(resultado.audio()).isNull();
        assertThat(resultado.toolsUsed()).isEmpty();

        verify(transcriptionModel, never()).transcribe(any(Resource.class));
        verify(textToSpeechModel, never()).call(anyString());
        verify(audit).recordSuccess(eq("TEXT"), eq("quanto gastei este mês?"), anyString(), any(), anyLong());
    }

    @Test
    @DisplayName("falha do provedor vira AssistantException e é registrada na auditoria")
    void falhaDoProvedorEhAuditada() {
        when(responseSpec.content()).thenThrow(new IllegalStateException("401 Unauthorized"));

        assertThatThrownBy(() -> service.handleText("gastei 10 reais", false))
                .isInstanceOf(AssistantException.class)
                .hasMessageContaining("não conseguiu processar");

        verify(audit).recordFailure(eq("TEXT"), eq("gastei 10 reais"), anyString(), anyLong());
    }

    @Test
    @DisplayName("falha na transcrição não chega a chamar o modelo de chat")
    void falhaNaTranscricao() {
        when(transcriptionModel.transcribe(any(Resource.class)))
                .thenThrow(new IllegalStateException("formato de áudio não suportado"));

        assertThatThrownBy(() -> service.handleVoice(new ByteArrayResource("x".getBytes()), true))
                .isInstanceOf(AssistantException.class)
                .hasMessageContaining("transcrever");

        verify(chatClient, never()).prompt();
        verify(audit).recordFailure(eq("VOICE"), eq(null), anyString(), anyLong());
    }
}
