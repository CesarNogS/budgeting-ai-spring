package dio.budgeting.domain;

import java.util.UUID;

/**
 * Identificador tipado da transação (strong typed identifier).
 *
 * <p>Evita que um {@code String} qualquer seja passado no lugar de um id — o
 * compilador cobra o tipo certo.
 */
public record TransactionId(UUID value) {

    public TransactionId {
        if (value == null) {
            throw new IllegalArgumentException("Id da transação não pode ser nulo.");
        }
    }

    public static TransactionId generate() {
        return new TransactionId(UUID.randomUUID());
    }

    public static TransactionId of(String value) {
        return new TransactionId(UUID.fromString(value));
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
