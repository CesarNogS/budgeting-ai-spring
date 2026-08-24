package dio.budgeting.infrastructure.ai;

import dio.budgeting.application.ListTransactionsByCategoryUseCase;
import dio.budgeting.application.PersistTransactionUseCase;
import dio.budgeting.application.SummarizeByCategoryUseCase;
import dio.budgeting.application.TotalSpentInPeriodUseCase;
import dio.budgeting.application.input.PersistTransactionInput;
import dio.budgeting.domain.InvalidTransactionException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

/**
 * Ferramentas expostas ao modelo (tool calling).
 *
 * <p>Cada método é uma capacidade real da aplicação. A classe não tem regra de
 * negócio: ela traduz o que o modelo mandou (texto solto) para o formato dos casos
 * de uso e devolve o resultado. É a fronteira entre a IA e o restante do sistema.
 *
 * <p><b>Melhoria:</b> erro de validação não vira exceção estourada no meio da
 * conversa. A ferramenta captura {@link InvalidTransactionException} e devolve
 * {@code {"erro": "..."}} — o modelo lê isso e explica o problema para a pessoa,
 * em vez de a chamada terminar em HTTP 500.
 */
@Component
public class BudgetingTools {

    private final PersistTransactionUseCase persistTransaction;
    private final ListTransactionsByCategoryUseCase listByCategory;
    private final SummarizeByCategoryUseCase summarizeByCategory;
    private final TotalSpentInPeriodUseCase totalInPeriod;
    private final ToolInvocationTracker tracker;

    public BudgetingTools(PersistTransactionUseCase persistTransaction,
                          ListTransactionsByCategoryUseCase listByCategory,
                          SummarizeByCategoryUseCase summarizeByCategory,
                          TotalSpentInPeriodUseCase totalInPeriod,
                          ToolInvocationTracker tracker) {
        this.persistTransaction = persistTransaction;
        this.listByCategory = listByCategory;
        this.summarizeByCategory = summarizeByCategory;
        this.totalInPeriod = totalInPeriod;
        this.tracker = tracker;
    }

    @Tool(name = "registrarTransacao",
            description = "Registra um gasto informado pela pessoa usuária. Use sempre que o comando "
                    + "descrever uma despesa já realizada (gastei, paguei, comprei).")
    public Object registrarTransacao(
            @ToolParam(description = "Descrição curta do gasto, por exemplo 'mercado' ou 'almoço no restaurante'")
            String descricao,
            @ToolParam(description = "Valor do gasto em reais, apenas o número. Exemplo: 45.90")
            double valor,
            @ToolParam(description = "Categoria do gasto: ALIMENTACAO, MORADIA, TRANSPORTE, SAUDE, EDUCACAO, "
                    + "LAZER, VESTUARIO, SERVICOS ou OUTROS")
            String categoria,
            @ToolParam(required = false,
                    description = "Data do gasto no formato AAAA-MM-DD. Omita para usar a data de hoje.")
            String data) {

        tracker.register("registrarTransacao");
        try {
            return persistTransaction.execute(new PersistTransactionInput(
                    descricao, BigDecimal.valueOf(valor), categoria, parseDate(data, LocalDate.now())));
        } catch (InvalidTransactionException e) {
            return Map.of("erro", e.getMessage());
        }
    }

    @Tool(name = "listarTransacoesPorCategoria",
            description = "Lista os gastos já registrados em uma categoria, do mais recente para o mais antigo.")
    public Object listarTransacoesPorCategoria(
            @ToolParam(description = "Categoria a consultar: ALIMENTACAO, MORADIA, TRANSPORTE, SAUDE, EDUCACAO, "
                    + "LAZER, VESTUARIO, SERVICOS ou OUTROS")
            String categoria) {

        tracker.register("listarTransacoesPorCategoria");
        return listByCategory.execute(categoria);
    }

    @Tool(name = "resumirGastosPorCategoria",
            description = "Resume quanto foi gasto em cada categoria dentro de um período, com total, "
                    + "quantidade de transações e participação percentual. Use para perguntas do tipo "
                    + "'com o que eu mais gastei'.")
    public Object resumirGastosPorCategoria(
            @ToolParam(required = false, description = "Data inicial no formato AAAA-MM-DD. "
                    + "Omita para usar o primeiro dia do mês atual.")
            String dataInicial,
            @ToolParam(required = false, description = "Data final no formato AAAA-MM-DD. "
                    + "Omita para usar a data de hoje.")
            String dataFinal) {

        tracker.register("resumirGastosPorCategoria");
        return summarizeByCategory.execute(
                parseDate(dataInicial, LocalDate.now().withDayOfMonth(1)),
                parseDate(dataFinal, LocalDate.now()));
    }

    @Tool(name = "totalGastoNoPeriodo",
            description = "Calcula o total gasto entre duas datas, com a quantidade de transações e o "
                    + "valor médio. Use para perguntas do tipo 'quanto eu gastei este mês'.")
    public Object totalGastoNoPeriodo(
            @ToolParam(required = false, description = "Data inicial no formato AAAA-MM-DD. "
                    + "Omita para usar o primeiro dia do mês atual.")
            String dataInicial,
            @ToolParam(required = false, description = "Data final no formato AAAA-MM-DD. "
                    + "Omita para usar a data de hoje.")
            String dataFinal) {

        tracker.register("totalGastoNoPeriodo");
        return totalInPeriod.execute(
                parseDate(dataInicial, LocalDate.now().withDayOfMonth(1)),
                parseDate(dataFinal, LocalDate.now()));
    }

    @Tool(name = "dataDeHoje",
            description = "Devolve a data de hoje no formato AAAA-MM-DD. Chame antes de registrar ou "
                    + "consultar quando o comando citar datas relativas como 'ontem', 'anteontem' ou "
                    + "'este mês'.")
    public Object dataDeHoje() {
        tracker.register("dataDeHoje");
        return Map.of("hoje", LocalDate.now().toString());
    }

    /** O modelo às vezes omite a data ou manda texto vazio — nesses casos vale o padrão. */
    private LocalDate parseDate(String value, LocalDate fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException e) {
            return fallback;
        }
    }
}
