package dio.budgeting.domain;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Categorias de despesa reconhecidas pelo sistema.
 *
 * <p>O modelo de linguagem escolhe a categoria a partir do comando falado, então
 * a conversão precisa ser tolerante: "Alimentação", "alimentacao" e "ALIMENTAÇÃO"
 * devem chegar ao mesmo valor. O que não for reconhecido cai em {@link #OUTROS}
 * em vez de quebrar o fluxo.
 */
public enum Category {

    ALIMENTACAO,
    MORADIA,
    TRANSPORTE,
    SAUDE,
    EDUCACAO,
    LAZER,
    VESTUARIO,
    SERVICOS,
    OUTROS;

    /** Converte texto livre em categoria, sem diferenciar acento ou caixa. */
    public static Category from(String texto) {
        if (texto == null || texto.isBlank()) {
            return OUTROS;
        }

        String normalizado = Normalizer.normalize(texto.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .toUpperCase(Locale.ROOT);

        for (Category categoria : values()) {
            if (categoria.name().equals(normalizado)) {
                return categoria;
            }
        }
        return OUTROS;
    }
}
