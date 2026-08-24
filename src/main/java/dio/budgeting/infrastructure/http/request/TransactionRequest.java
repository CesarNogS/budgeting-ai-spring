package dio.budgeting.infrastructure.http.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Corpo do POST de transação.
 *
 * <p>As anotações aqui dão erro 400 cedo, com mensagem por campo. As regras de
 * negócio de verdade continuam no domínio — esta validação é só a porta de entrada.
 */
public record TransactionRequest(
        @NotBlank(message = "A descrição é obrigatória")
        String description,

        @NotNull(message = "O valor é obrigatório")
        @Positive(message = "O valor precisa ser maior que zero")
        BigDecimal amount,

        @NotBlank(message = "A categoria é obrigatória")
        String category,

        LocalDate occurredOn) {
}
