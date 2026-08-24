package dio.budgeting.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** As regras que impedem uma transação inválida de existir. */
class TransactionTest {

    @Test
    @DisplayName("cria transação válida e arredonda o valor para duas casas")
    void criaTransacaoValida() {
        Transaction transaction = Transaction.create(
                "  mercado  ", new BigDecimal("45.909"), Category.ALIMENTACAO, LocalDate.now());

        assertThat(transaction.description()).isEqualTo("mercado");
        assertThat(transaction.amount()).isEqualByComparingTo("45.91");
        assertThat(transaction.id()).isNotNull();
        assertThat(transaction.registeredAt()).isNotNull();
    }

    @Test
    @DisplayName("recusa valor zero ou negativo")
    void recusaValorNaoPositivo() {
        assertThatThrownBy(() -> Transaction.create("mercado", BigDecimal.ZERO, Category.ALIMENTACAO, LocalDate.now()))
                .isInstanceOf(InvalidTransactionException.class)
                .hasMessageContaining("maior que zero");

        assertThatThrownBy(() -> Transaction.create("mercado", new BigDecimal("-10"), Category.ALIMENTACAO,
                LocalDate.now()))
                .isInstanceOf(InvalidTransactionException.class)
                .hasMessageContaining("maior que zero");
    }

    @Test
    @DisplayName("recusa valor acima do teto de sanidade")
    void recusaValorAcimaDoTeto() {
        assertThatThrownBy(() -> Transaction.create("carro", new BigDecimal("1000000.01"), Category.TRANSPORTE,
                LocalDate.now()))
                .isInstanceOf(InvalidTransactionException.class)
                .hasMessageContaining("passa do limite");
    }

    @Test
    @DisplayName("recusa descrição vazia")
    void recusaDescricaoVazia() {
        assertThatThrownBy(() -> Transaction.create("   ", new BigDecimal("10"), Category.OUTROS, LocalDate.now()))
                .isInstanceOf(InvalidTransactionException.class)
                .hasMessageContaining("descrição");
    }

    @Test
    @DisplayName("recusa data futura")
    void recusaDataFutura() {
        assertThatThrownBy(() -> Transaction.create("mercado", new BigDecimal("10"), Category.ALIMENTACAO,
                LocalDate.now().plusDays(1)))
                .isInstanceOf(InvalidTransactionException.class)
                .hasMessageContaining("futura");
    }

    @Test
    @DisplayName("recusa data muito antiga")
    void recusaDataMuitoAntiga() {
        assertThatThrownBy(() -> Transaction.create("mercado", new BigDecimal("10"), Category.ALIMENTACAO,
                LocalDate.now().minusYears(6)))
                .isInstanceOf(InvalidTransactionException.class)
                .hasMessageContaining("anos");
    }

    @Test
    @DisplayName("categoria aceita acento e caixa diferentes, e cai em OUTROS quando não reconhece")
    void converteCategoria() {
        assertThat(Category.from("Alimentação")).isEqualTo(Category.ALIMENTACAO);
        assertThat(Category.from("alimentacao")).isEqualTo(Category.ALIMENTACAO);
        assertThat(Category.from("SAÚDE")).isEqualTo(Category.SAUDE);
        assertThat(Category.from("criptomoedas")).isEqualTo(Category.OUTROS);
        assertThat(Category.from(null)).isEqualTo(Category.OUTROS);
    }
}
