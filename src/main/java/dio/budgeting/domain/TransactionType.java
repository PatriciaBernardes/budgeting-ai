package dio.budgeting.domain;

/**
 * Direcao do dinheiro. Toda transacao e receita ou despesa.
 *
 * Isso resolve o problema central do projeto base, que so somava valores e
 * nao sabia distinguir entrada de saida. Com o tipo, o saldo passa a ser
 * possivel: saldo inicial + receitas - despesas.
 */
public enum TransactionType {

    INCOME("receita"),
    EXPENSE("despesa");

    private final String label;

    TransactionType(String label) {
        this.label = label;
    }

    // Rotulo em portugues usado nas respostas ao usuario, sem acento para
    // evitar problema de encoding no console do Windows.
    public String label() {
        return label;
    }

    // Converte texto vindo do modelo de IA ou de um parametro de URL.
    public static TransactionType fromLabel(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Tipo da transacao e obrigatorio");
        }
        String normalized = value.trim().toUpperCase();
        for (TransactionType type : values()) {
            if (type.name().equals(normalized) || type.label.equalsIgnoreCase(value.trim())) {
                return type;
            }
        }
        throw new IllegalArgumentException(
                "Tipo invalido: " + value + ". Use INCOME ou EXPENSE.");
    }
}