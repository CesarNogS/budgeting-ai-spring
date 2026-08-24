package dio.budgeting.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Transação financeira registrada pelo assistente ou pela API REST.
 *
 * <p><b>Melhoria em relação ao projeto base:</b> as regras de validação moram aqui,
 * no construtor canônico. Não existe caminho — nem pelo REST, nem pelo tool calling —
 * que crie uma transação inválida, porque o objeto se recusa a existir.
 */
public record Transaction(
        TransactionId id,
        String description,
        BigDecimal amount,
        Category category,
        LocalDate occurredOn,
        Instant registeredAt) {

    /** Teto de sanidade: acima disso é quase certo erro de transcrição do áudio. */
    public static final BigDecimal MAX_AMOUNT = new BigDecimal("1000000");

    public static final int MAX_DESCRIPTION_LENGTH = 120;

    /** Um gasto muito antigo geralmente é data mal interpretada pelo modelo. */
    public static final int MAX_YEARS_IN_THE_PAST = 5;

    public Transaction {
        if (id == null) {
            throw new InvalidTransactionException("Transação sem identificador.");
        }
        if (description == null || description.isBlank()) {
            throw new InvalidTransactionException("A descrição da transação é obrigatória.");
        }
        description = description.trim();
        if (description.length() > MAX_DESCRIPTION_LENGTH) {
            throw new InvalidTransactionException(
                    "A descrição não pode passar de " + MAX_DESCRIPTION_LENGTH + " caracteres.");
        }
        if (amount == null) {
            throw new InvalidTransactionException("O valor da transação é obrigatório.");
        }
        if (amount.signum() <= 0) {
            throw new InvalidTransactionException("O valor da transação precisa ser maior que zero.");
        }
        if (amount.compareTo(MAX_AMOUNT) > 0) {
            throw new InvalidTransactionException(
                    "O valor informado (" + amount + ") passa do limite de " + MAX_AMOUNT
                            + ". Confirme o valor antes de registrar.");
        }
        amount = amount.setScale(2, java.math.RoundingMode.HALF_UP);
        if (category == null) {
            throw new InvalidTransactionException("A categoria da transação é obrigatória.");
        }
        if (occurredOn == null) {
            throw new InvalidTransactionException("A data da transação é obrigatória.");
        }
        if (occurredOn.isAfter(LocalDate.now())) {
            throw new InvalidTransactionException("Não é possível registrar uma transação com data futura.");
        }
        if (occurredOn.isBefore(LocalDate.now().minusYears(MAX_YEARS_IN_THE_PAST))) {
            throw new InvalidTransactionException(
                    "A data informada tem mais de " + MAX_YEARS_IN_THE_PAST + " anos. Confirme a data do gasto.");
        }
        if (registeredAt == null) {
            throw new InvalidTransactionException("Momento de registro não informado.");
        }
    }

    /** Cria uma transação nova, gerando id e carimbando o momento do registro. */
    public static Transaction create(String description, BigDecimal amount, Category category, LocalDate occurredOn) {
        return new Transaction(TransactionId.generate(), description, amount, category, occurredOn, Instant.now());
    }
}
