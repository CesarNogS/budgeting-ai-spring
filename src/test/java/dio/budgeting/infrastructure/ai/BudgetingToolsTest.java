package dio.budgeting.infrastructure.ai;

import static org.assertj.core.api.Assertions.assertThat;

import dio.budgeting.application.ListTransactionsByCategoryUseCase;
import dio.budgeting.application.PersistTransactionUseCase;
import dio.budgeting.application.SummarizeByCategoryUseCase;
import dio.budgeting.application.TotalSpentInPeriodUseCase;
import dio.budgeting.application.output.PeriodTotalOutput;
import dio.budgeting.application.output.TransactionOutput;
import dio.budgeting.support.InMemoryTransactionRepository;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Testa o contrato das ferramentas expostas ao modelo — a parte que roda de verdade
 * quando a IA decide chamar uma função.
 */
class BudgetingToolsTest {

    private InMemoryTransactionRepository repository;
    private ToolInvocationTracker tracker;
    private BudgetingTools tools;

    @BeforeEach
    void setUp() {
        repository = new InMemoryTransactionRepository();
        tracker = new ToolInvocationTracker();
        tools = new BudgetingTools(
                new PersistTransactionUseCase(repository),
                new ListTransactionsByCategoryUseCase(repository),
                new SummarizeByCategoryUseCase(repository),
                new TotalSpentInPeriodUseCase(repository),
                tracker);
        tracker.start();
    }

    @Test
    @DisplayName("registrar transação válida persiste e devolve os dados gravados")
    void registraTransacao() {
        Object resultado = tools.registrarTransacao("mercado", 45.90, "Alimentação", null);

        assertThat(resultado).isInstanceOf(TransactionOutput.class);
        TransactionOutput saida = (TransactionOutput) resultado;
        assertThat(saida.category()).isEqualTo("ALIMENTACAO");
        assertThat(saida.amount()).isEqualByComparingTo("45.90");
        assertThat(repository.size()).isEqualTo(1);
    }

    @Test
    @DisplayName("valor inválido devolve erro legível ao modelo, sem lançar exceção")
    void devolveErroEmVezDeExplodir() {
        Object resultado = tools.registrarTransacao("mercado", -10, "ALIMENTACAO", null);

        assertThat(resultado).isInstanceOf(Map.class);
        assertThat(((Map<?, ?>) resultado).get("erro").toString()).contains("maior que zero");
        assertThat(repository.size()).isZero();
    }

    @Test
    @DisplayName("data futura também vira erro tratado")
    void dataFuturaViraErro() {
        String amanha = LocalDate.now().plusDays(1).toString();

        Object resultado = tools.registrarTransacao("mercado", 10, "ALIMENTACAO", amanha);

        assertThat(((Map<?, ?>) resultado).get("erro").toString()).contains("futura");
        assertThat(repository.size()).isZero();
    }

    @Test
    @DisplayName("data em formato inesperado cai no padrão em vez de quebrar")
    void dataInvalidaUsaPadrao() {
        Object resultado = tools.registrarTransacao("mercado", 10, "ALIMENTACAO", "ontem");

        assertThat(resultado).isInstanceOf(TransactionOutput.class);
        assertThat(((TransactionOutput) resultado).occurredOn()).isEqualTo(LocalDate.now());
    }

    @Test
    @DisplayName("consulta de total no período usa o mês atual quando as datas são omitidas")
    void totalNoPeriodoComPadrao() {
        tools.registrarTransacao("mercado", 100, "ALIMENTACAO", null);
        tools.registrarTransacao("ônibus", 50, "TRANSPORTE", null);

        Object resultado = tools.totalGastoNoPeriodo(null, null);

        assertThat(resultado).isInstanceOf(PeriodTotalOutput.class);
        assertThat(((PeriodTotalOutput) resultado).total()).isEqualByComparingTo("150.00");
    }

    @Test
    @DisplayName("dataDeHoje devolve a data corrente em ISO")
    void dataDeHoje() {
        Object resultado = tools.dataDeHoje();

        assertThat(((Map<?, ?>) resultado).get("hoje")).isEqualTo(LocalDate.now().toString());
    }

    @Test
    @DisplayName("cada chamada de ferramenta fica registrada para a auditoria")
    void registraFerramentasAcionadas() {
        tools.registrarTransacao("mercado", 10, "ALIMENTACAO", null);
        tools.totalGastoNoPeriodo(null, null);
        tools.dataDeHoje();

        assertThat(tracker.collect())
                .containsExactly("registrarTransacao", "totalGastoNoPeriodo", "dataDeHoje");
    }
}
