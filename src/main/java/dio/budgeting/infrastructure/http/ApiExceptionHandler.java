package dio.budgeting.infrastructure.http;

import dio.budgeting.domain.InvalidTransactionException;
import dio.budgeting.infrastructure.ai.AssistantException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Traduz exceções em respostas HTTP com mensagem legível.
 *
 * <p>Sem isso, uma regra de negócio violada viraria 500 e a pessoa usuária receberia
 * "Internal Server Error" no lugar de "o valor precisa ser maior que zero".
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(InvalidTransactionException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidTransaction(InvalidTransactionException e) {
        return build(HttpStatus.UNPROCESSABLE_ENTITY, e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException e) {
        String mensagem = e.getBindingResult().getFieldErrors().stream()
                .map(erro -> erro.getField() + ": " + erro.getDefaultMessage())
                .reduce((a, b) -> a + "; " + b)
                .orElse("Requisição inválida.");

        return build(HttpStatus.BAD_REQUEST, mensagem);
    }

    @ExceptionHandler(AssistantException.class)
    public ResponseEntity<Map<String, Object>> handleAssistant(AssistantException e) {
        String causa = e.getCause() == null ? e.getMessage() : e.getCause().getMessage();
        return build(HttpStatus.BAD_GATEWAY, e.getMessage() + " Detalhe: " + causa);
    }

    private ResponseEntity<Map<String, Object>> build(HttpStatus status, String mensagem) {
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("timestamp", Instant.now());
        corpo.put("status", status.value());
        corpo.put("error", status.getReasonPhrase());
        corpo.put("message", mensagem);

        return ResponseEntity.status(status).body(corpo);
    }
}
