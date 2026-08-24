package dio.budgeting.domain;

/**
 * Regra de negócio violada ao montar uma transação.
 *
 * <p>A mensagem é escrita para ser lida por uma pessoa: ela chega tanto na
 * resposta HTTP quanto de volta ao modelo, que a transforma em uma frase natural
 * para quem falou o comando.
 */
public class InvalidTransactionException extends RuntimeException {

    public InvalidTransactionException(String mensagem) {
        super(mensagem);
    }
}
