package dio.budgeting.infrastructure.http;

import dio.budgeting.application.ListTransactionsByCategoryUseCase;
import dio.budgeting.application.PersistTransactionUseCase;
import dio.budgeting.application.SummarizeByCategoryUseCase;
import dio.budgeting.application.TotalSpentInPeriodUseCase;
import dio.budgeting.application.input.PersistTransactionInput;
import dio.budgeting.application.output.CategorySummaryOutput;
import dio.budgeting.application.output.PeriodTotalOutput;
import dio.budgeting.application.output.TransactionOutput;
import dio.budgeting.infrastructure.http.request.TransactionRequest;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * API REST de transações — os mesmos casos de uso que a IA aciona por tool calling.
 *
 * <p>Ter as duas portas apontando para o mesmo caso de uso é o que dá para testar o
 * comportamento do sistema sem depender do modelo.
 */
@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final PersistTransactionUseCase persistTransaction;
    private final ListTransactionsByCategoryUseCase listByCategory;
    private final SummarizeByCategoryUseCase summarizeByCategory;
    private final TotalSpentInPeriodUseCase totalInPeriod;

    public TransactionController(PersistTransactionUseCase persistTransaction,
                                 ListTransactionsByCategoryUseCase listByCategory,
                                 SummarizeByCategoryUseCase summarizeByCategory,
                                 TotalSpentInPeriodUseCase totalInPeriod) {
        this.persistTransaction = persistTransaction;
        this.listByCategory = listByCategory;
        this.summarizeByCategory = summarizeByCategory;
        this.totalInPeriod = totalInPeriod;
    }

    @PostMapping
    public ResponseEntity<TransactionOutput> create(@Valid @RequestBody TransactionRequest request) {
        TransactionOutput created = persistTransaction.execute(new PersistTransactionInput(
                request.description(), request.amount(), request.category(), request.occurredOn()));

        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public List<TransactionOutput> listByCategory(@RequestParam String category) {
        return listByCategory.execute(category);
    }

    /** Melhoria: resumo por categoria no período. */
    @GetMapping("/summary")
    public List<CategorySummaryOutput> summary(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {

        return summarizeByCategory.execute(startOrFirstDayOfMonth(start), endOrToday(end));
    }

    /** Melhoria: total gasto no período. */
    @GetMapping("/total")
    public PeriodTotalOutput total(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {

        return totalInPeriod.execute(startOrFirstDayOfMonth(start), endOrToday(end));
    }

    private LocalDate startOrFirstDayOfMonth(LocalDate start) {
        return start == null ? LocalDate.now().withDayOfMonth(1) : start;
    }

    private LocalDate endOrToday(LocalDate end) {
        return end == null ? LocalDate.now() : end;
    }
}
