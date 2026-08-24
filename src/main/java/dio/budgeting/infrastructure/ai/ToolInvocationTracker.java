package dio.budgeting.infrastructure.ai;

import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * <b>Melhoria (auditoria):</b> registra quais ferramentas o modelo acionou durante
 * uma interação.
 *
 * <p>O tool calling acontece dentro da chamada ao {@code ChatClient} e, por padrão,
 * o que foi executado não aparece na resposta final — o modelo devolve só o texto.
 * Um {@link ThreadLocal} resolve isso de forma simples: as ferramentas rodam na
 * mesma thread da requisição, então basta a ferramenta anotar seu nome e o serviço
 * ler a lista ao final.
 */
@Component
public class ToolInvocationTracker {

    private final ThreadLocal<List<String>> invocations = ThreadLocal.withInitial(ArrayList::new);

    public void start() {
        invocations.get().clear();
    }

    public void register(String toolName) {
        invocations.get().add(toolName);
    }

    /** Devolve o que foi acionado e limpa a thread, evitando vazamento entre requisições. */
    public List<String> collect() {
        List<String> collected = List.copyOf(invocations.get());
        invocations.remove();
        return collected;
    }
}
