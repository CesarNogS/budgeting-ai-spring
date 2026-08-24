package dio.budgeting.infrastructure.ai;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

/**
 * Monta o {@link ChatClient} do assistente: mensagem de sistema fixa e as
 * ferramentas de orçamento registradas por padrão.
 *
 * <p>Registrar as ferramentas aqui, e não em cada chamada, mantém o serviço que
 * usa o cliente livre de detalhes de configuração.
 */
@Configuration
public class ChatClientConfig {

    @Bean
    public ChatClient budgetingChatClient(
            ChatClient.Builder builder,
            BudgetingTools budgetingTools,
            @Value("classpath:prompts/system-message.st") Resource systemMessage) {

        return builder
                .defaultSystem(systemMessage)
                .defaultTools(budgetingTools)
                .build();
    }
}
