package dio.budgeting;

import static org.assertj.core.api.Assertions.assertThat;

import dio.budgeting.infrastructure.ai.AssistantService;
import dio.budgeting.infrastructure.ai.BudgetingTools;
import dio.budgeting.infrastructure.http.AssistantController;
import dio.budgeting.infrastructure.http.TransactionController;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Sobe o contexto completo com H2 e sem chave de API válida.
 *
 * <p>Garante que a aplicação inicializa mesmo sem credencial — as chamadas de IA é
 * que falham, não o start. Isso mantém o projeto explorável por quem clona o
 * repositório e ainda não tem uma chave da OpenAI.
 */
@SpringBootTest
class BudgetingApplicationTests {

    @Autowired
    private ChatClient chatClient;

    @Autowired
    private BudgetingTools budgetingTools;

    @Autowired
    private AssistantService assistantService;

    @Autowired
    private TransactionController transactionController;

    @Autowired
    private AssistantController assistantController;

    @Test
    @DisplayName("contexto sobe com o ChatClient, as ferramentas e os controllers registrados")
    void contextLoads() {
        assertThat(chatClient).isNotNull();
        assertThat(budgetingTools).isNotNull();
        assertThat(assistantService).isNotNull();
        assertThat(transactionController).isNotNull();
        assertThat(assistantController).isNotNull();
    }
}
