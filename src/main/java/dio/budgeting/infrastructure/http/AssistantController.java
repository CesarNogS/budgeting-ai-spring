package dio.budgeting.infrastructure.http;

import dio.budgeting.infrastructure.ai.AssistantResult;
import dio.budgeting.infrastructure.ai.AssistantService;
import dio.budgeting.infrastructure.http.request.AssistantTextRequest;
import dio.budgeting.infrastructure.http.response.AssistantResponse;
import jakarta.validation.Valid;
import java.io.IOException;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Entrada do assistente: comando escrito ou arquivo de áudio. */
@RestController
@RequestMapping("/api/assistant")
public class AssistantController {

    private final AssistantService assistant;

    public AssistantController(AssistantService assistant) {
        this.assistant = assistant;
    }

    /**
     * Melhoria: canal de texto. Mesmo fluxo de tool calling do áudio, sem gastar
     * transcrição — é o jeito mais rápido de testar a API.
     */
    @PostMapping("/text")
    public AssistantResponse text(@Valid @RequestBody AssistantTextRequest request) {
        return AssistantResponse.from(assistant.handleText(request.message(), request.withAudio()));
    }

    /** Fluxo principal: áudio entra, JSON sai com transcrição, resposta e MP3 em base64. */
    @PostMapping(value = "/voice", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public AssistantResponse voice(
            @RequestParam("file") MultipartFile file,
            @RequestParam(defaultValue = "true") boolean withAudio) throws IOException {

        return AssistantResponse.from(assistant.handleVoice(toResource(file), withAudio));
    }

    /** Mesmo fluxo, devolvendo o MP3 direto — bom para ouvir a resposta no navegador. */
    @PostMapping(value = "/voice/mp3", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<byte[]> voiceAsAudio(@RequestParam("file") MultipartFile file) throws IOException {
        AssistantResult result = assistant.handleVoice(toResource(file), true);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.valueOf("audio/mpeg"));
        headers.setContentDisposition(ContentDisposition.inline().filename("resposta.mp3").build());
        // A transcrição e a resposta em texto viajam no cabeçalho, já que o corpo é o áudio.
        headers.add("X-Transcript", sanitize(result.userMessage()));
        headers.add("X-Answer", sanitize(result.answer()));

        return new ResponseEntity<>(result.audio(), headers, org.springframework.http.HttpStatus.OK);
    }

    /**
     * O provedor identifica o formato do áudio pela extensão do arquivo, então o
     * nome original precisa ser preservado no {@link Resource}.
     */
    private Resource toResource(MultipartFile file) throws IOException {
        String filename = file.getOriginalFilename() == null ? "audio.mp3" : file.getOriginalFilename();
        return new ByteArrayResource(file.getBytes()) {
            @Override
            public String getFilename() {
                return filename;
            }
        };
    }

    /** Cabeçalho HTTP só aceita ISO-8859-1; acento vira "?" se não for tratado. */
    private String sanitize(String value) {
        if (value == null) {
            return "";
        }
        return new String(value.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                java.nio.charset.StandardCharsets.ISO_8859_1);
    }
}
