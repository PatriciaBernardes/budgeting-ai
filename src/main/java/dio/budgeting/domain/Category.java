package dio.budgeting.domain;

/**
 * Categoria da transacao.
 *
 * Enum, e nao tabela no banco, por tres motivos: o conjunto e pequeno e
 * muda raramente, o modelo de IA escolhe melhor entre opcoes fechadas do que
 * inventando texto livre, e o dashboard da Etapa 11 ganha agrupamento estavel.
 * Se um dia a lista precisar ser editavel pelo usuario, ela vira entidade,
 * e o resto do codigo, que depende do tipo Category, continua compilando.
 */
public enum Category {

    SALARIO("salario"),
    MORADIA("moradia"),
    ALIMENTACAO("alimentacao"),
    TRANSPORTE("transporte"),
    SAUDE("saude"),
    EDUCACAO("educacao"),
    LAZER("lazer"),
    OUTROS("outros");

    private final String label;

    Category(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static Category fromLabel(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Categoria e obrigatoria");
        }
        String normalized = value.trim();
        for (Category category : values()) {
            if (category.name().equalsIgnoreCase(normalized)
                    || category.label.equalsIgnoreCase(normalized)) {
                return category;
            }
        }
        throw new IllegalArgumentException(
                "Categoria invalida: " + value + ". Valores aceitos: "
                        + java.util.Arrays.toString(values()));
    }
}