package dio.budgeting.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dio.budgeting.application.input.PersistTransactionInput;
import dio.budgeting.application.output.CategorySummaryOutput;
import dio.budgeting.application.output.PeriodTotalOutput;
import dio.budgeting.application.output.TransactionOutput;
import dio.budgeting.domain.Category;
import dio.budgeting.domain.InvalidTransactionException;
import dio.budgeting.domain.Transaction;
import dio.budgeting.support.InMemoryTransactionRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Casos de uso rodando contra um repositório em memória — sem Spring, sem banco. */
class BudgetingUseCasesTest {

    private InMemoryTransactionRepository repository;
    private PersistTransactionUseCase persist;
    private ListTransactionsByCategoryUseCase listByCategory;
    private SummarizeByCategoryUseCase summarize;
    private TotalSpentInPeriodUseCase total;

    @BeforeEach
    void setUp() {
        repository = new InMemoryTransactionRepository();
        persist = new PersistTransactionUseCase(repository);
        listByCategory = new ListTransactionsByCategoryUseCase(repository);
        summarize = new SummarizeByCategoryUseCase(repository);
        total = new TotalSpentInPeriodUseCase(repository);
    }

    @Test
    @DisplayName("registra transação e usa a data de hoje quando ela não vem informada")
    void registraTransacao() {
        TransactionOutput saida = persist.execute(new PersistTransactionInput(
                "mercado", new BigDecimal("45.90"), "Alimentação", null));

        assertThat(saida.category()).isEqualTo("ALIMENTACAO");
        assertThat(saida.amount()).isEqualByComparingTo("45.90");
        assertThat(saida.occurredOn()).isEqualTo(LocalDate.now());
        assertThat(repository.size()).isEqualTo(1);
    }

    @Test
    @DisplayName("transação inválida não chega ao repositório")
    void naoPersisteTransacaoInvalida() {
        assertThatThrownBy(() -> persist.execute(new PersistTransactionInput(
                "mercado", new BigDecimal("-1"), "ALIMENTACAO", null)))
                .isInstanceOf(InvalidTransactionException.class);

        assertThat(repository.size()).isZero();
    }

    @Test
    @DisplayName("lista da categoria vem da mais recente para a mais antiga")
    void listaPorCategoria() {
        repository.save(Transaction.create("almoço", new BigDecimal("30"), Category.ALIMENTACAO,
                LocalDate.now().minusDays(5)));
        repository.save(Transaction.create("mercado", new BigDecimal("120"), Category.ALIMENTACAO,
                LocalDate.now().minusDays(1)));
        repository.save(Transaction.create("gasolina", new BigDecimal("200"), Category.TRANSPORTE,
                LocalDate.now()));

        List<TransactionOutput> saida = listByCategory.execute("alimentacao");

        assertThat(saida).hasSize(2);
        assertThat(saida.get(0).description()).isEqualTo("mercado");
        assertThat(saida.get(1).description()).isEqualTo("almoço");
    }

    @Test
    @DisplayName("resumo por categoria soma, ordena por maior gasto e calcula o percentual")
    void resumePorCategoria() {
        repository.save(Transaction.create("mercado", new BigDecimal("100"), Category.ALIMENTACAO, LocalDate.now()));
        repository.save(Transaction.create("padaria", new BigDecimal("50"), Category.ALIMENTACAO, LocalDate.now()));
        repository.save(Transaction.create("ônibus", new BigDecimal("50"), Category.TRANSPORTE, LocalDate.now()));

        List<CategorySummaryOutput> resumo = summarize.execute(
                LocalDate.now().minusDays(1), LocalDate.now());

        assertThat(resumo).hasSize(2);

        assertThat(resumo.get(0).category()).isEqualTo("ALIMENTACAO");
        assertThat(resumo.get(0).total()).isEqualByComparingTo("150.00");
        assertThat(resumo.get(0).transactions()).isEqualTo(2);
        assertThat(resumo.get(0).percentageOfPeriod()).isEqualByComparingTo("75.00");

        assertThat(resumo.get(1).category()).isEqualTo("TRANSPORTE");
        assertThat(resumo.get(1).percentageOfPeriod()).isEqualByComparingTo("25.00");
    }

    @Test
    @DisplayName("total do período ignora transações fora do intervalo e calcula a média")
    void totalDoPeriodo() {
        repository.save(Transaction.create("mercado", new BigDecimal("100"), Category.ALIMENTACAO,
                LocalDate.now().minusDays(2)));
        repository.save(Transaction.create("farmácia", new BigDecimal("50"), Category.SAUDE,
                LocalDate.now().minusDays(1)));
        repository.save(Transaction.create("cinema", new BigDecimal("80"), Category.LAZER,
                LocalDate.now().minusDays(20)));

        PeriodTotalOutput saida = total.execute(LocalDate.now().minusDays(3), LocalDate.now());

        assertThat(saida.transactions()).isEqualTo(2);
        assertThat(saida.total()).isEqualByComparingTo("150.00");
        assertThat(saida.average()).isEqualByComparingTo("75.00");
    }

    @Test
    @DisplayName("período sem transações devolve zero em vez de estourar")
    void periodoVazio() {
        PeriodTotalOutput saida = total.execute(LocalDate.now().minusDays(3), LocalDate.now());

        assertThat(saida.transactions()).isZero();
        assertThat(saida.total()).isEqualByComparingTo("0.00");
        assertThat(saida.average()).isEqualByComparingTo("0.00");
        assertThat(summarize.execute(LocalDate.now().minusDays(3), LocalDate.now())).isEmpty();
    }
}
