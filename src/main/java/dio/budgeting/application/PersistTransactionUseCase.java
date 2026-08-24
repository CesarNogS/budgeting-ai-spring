package dio.budgeting.application;

import dio.budgeting.application.input.PersistTransactionInput;
import dio.budgeting.application.output.TransactionOutput;
import dio.budgeting.domain.Category;
import dio.budgeting.domain.Transaction;
import dio.budgeting.domain.TransactionRepository;
import java.time.LocalDate;
import org.springframework.stereotype.Service;

/**
 * Registra uma transação.
 *
 * <p>Mesmo caso de uso serve ao endpoint REST e à ferramenta de IA — é o que
 * garante que o comando de voz não tem um caminho paralelo, com regras próprias,
 * para gravar no banco.
 */
@Service
public class PersistTransactionUseCase {

    private final TransactionRepository repository;

    public PersistTransactionUseCase(TransactionRepository repository) {
        this.repository = repository;
    }

    public TransactionOutput execute(PersistTransactionInput input) {
        LocalDate occurredOn = input.occurredOn() == null ? LocalDate.now() : input.occurredOn();

        Transaction transaction = Transaction.create(
                input.description(),
                input.amount(),
                Category.from(input.category()),
                occurredOn);

        return TransactionOutput.from(repository.save(transaction));
    }
}
