package dio.budgeting.infrastructure.http.request;

import jakarta.validation.constraints.NotBlank;

/** Comando escrito enviado ao assistente. */
public record AssistantTextRequest(
        @NotBlank(message = "A mensagem é obrigatória")
        String message,

        /** Quando verdadeiro, a resposta também volta em MP3 (base64). */
        boolean withAudio) {
}
