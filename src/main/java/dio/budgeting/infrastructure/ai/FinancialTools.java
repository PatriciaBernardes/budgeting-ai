package dio.budgeting.infrastructure.ai;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import dio.budgeting.application.CalculateBalanceSummaryUseCase;
import dio.budgeting.application.ListTransactionsByCategoryUseCase;
import dio.budgeting.application.PersistTransactionUseCase;
import dio.budgeting.application.input.PersistTransactionInput;
import dio.budgeting.application.output.BalanceSummaryOutput;
import dio.budgeting.application.output.TransactionOutput;
import dio.budgeting.domain.Category;
import dio.budgeting.domain.TransactionType;

/**
 * Ferramentas que o modelo de IA pode chamar.
 *
 * Mora em infrastructure/ai porque e um detalhe de integracao com o provedor,
 * nao regra de negocio. Cada metodo apenas delega para um caso de uso: nao ha
 * validacao aqui, porque a validacao e do dominio e roda em Transaction.create.
 *
 * Duas decisoes importantes:
 *
 * 1. Os metodos devolvem String formatada, nao objeto. O modelo interpreta
 *    "Saldo atual: R$ 10.149,50" com muito menos erro do que um JSON com
 *    chaves em ingles e ponto decimal. A formatacao pronta tambem evita que
 *    o modelo invente o formato da moeda.
 *
 * 2. A descricao de cada @Tool e o unico criterio que o modelo tem para
 *    escolher a ferramenta. Descricao vaga gera escolha errada, entao cada
 *    uma diz exatamente quando usar.
 */
@Component
public class FinancialTools {

    private final PersistTransactionUseCase persistTransactionUseCase;
    private final ListTransactionsByCategoryUseCase listTransactionsUseCase;
    private final CalculateBalanceSummaryUseCase calculateBalanceSummaryUseCase;

    public FinancialTools(PersistTransactionUseCase persistTransactionUseCase,
                        ListTransactionsByCategoryUseCase listTransactionsUseCase,
                        CalculateBalanceSummaryUseCase calculateBalanceSummaryUseCase) {
        this.persistTransactionUseCase = persistTransactionUseCase;
        this.listTransactionsUseCase = listTransactionsUseCase;
        this.calculateBalanceSummaryUseCase = calculateBalanceSummaryUseCase;
    }

    /**
     * Registra um gasto ou uma receita.
     *
     * valor chega como String e nao como BigDecimal de proposito: modelos
     * costumam enviar "350,50" e BigDecimal.valueOf("350,50") estoura. O
     * parse tolerante abaixo aceita "350,50", "350.50" e "R$ 350,50".
     */
    @Tool(description = """
            Registra uma nova transacao financeira, despesa ou receita.
            Use quando o usuario informar que gastou, pagou, comprou ou recebeu dinheiro.
            Exemplos: "gastei 50 no mercado", "recebi 2000 de freela".
            """)
    public String registrarTransacao(
            @ToolParam(description = "Descricao curta do que foi gasto ou recebido, em portugues")
            String descricao,

            @ToolParam(description = "Valor sempre positivo. Exemplo: 350.50")
            String valor,

            @ToolParam(description = "EXPENSE para gasto, INCOME para receita")
            String tipo,

            @ToolParam(description = """
                    Categoria do gasto. Obrigatoria quando tipo for EXPENSE.
                    Valores: SALARIO, MORADIA, ALIMENTACAO, TRANSPORTE, SAUDE,
                    EDUCACAO, LAZER, OUTROS.
                    """)
            String categoria,

            @ToolParam(description = """
                    Data no formato YYYY-MM-DD. OMITA este parametro na maioria dos casos:
                    o sistema usa a data de hoje automaticamente.
                    So preencha quando o usuario disser explicitamente uma data,
                    por exemplo "ontem", "dia 5" ou "no dia 01/12".
                    NUNCA invente uma data.
                    """)
            String data) {

        try {
            BigDecimal amount = parseAmount(valor);
            TransactionType type = TransactionType.fromLabel(tipo);
            Category parsedCategory = (categoria == null || categoria.isBlank())
                    ? null
                    : Category.fromLabel(categoria);
            LocalDate occurredAt = (data == null || data.isBlank())
                    ? null
                    : LocalDate.parse(data.trim());

            TransactionOutput output = persistTransactionUseCase.execute(new PersistTransactionInput(
                    descricao, amount, type, parsedCategory, occurredAt));

            return "Transacao registrada: " + output.description()
                    + " | " + (output.type() == TransactionType.EXPENSE ? "despesa" : "receita")
                    + " | " + formatMoney(output.amount())
                    + (output.category() == null ? "" : " | " + output.category().label())
                    + " | " + output.occurredAt();

        } catch (IllegalArgumentException exception) {
            // Devolver o erro como texto, e nao lancar excecao: assim o modelo
            // le o motivo e pede o dado que falta ao usuario, em vez de a
            // requisicao inteira falhar com 500.
            return "Nao foi possivel registrar: " + exception.getMessage();
        }
    }

    @Tool(description = """
            Lista as transacoes registradas, opcionalmente filtradas por categoria.
            Use quando o usuario perguntar o que gastou, pedir extrato ou quiser
            ver os lancamentos de uma categoria especifica.
            """)
    public String listarTransacoes(
            @ToolParam(description = """
                    Categoria a filtrar. Omita para listar todas.
                    Valores: SALARIO, MORADIA, ALIMENTACAO, TRANSPORTE, SAUDE,
                    EDUCACAO, LAZER, OUTROS.
                    """)
            String categoria) {

        try {
            Category filter = (categoria == null || categoria.isBlank())
                    ? null
                    : Category.fromLabel(categoria);

            List<TransactionOutput> transactions = listTransactionsUseCase.execute(filter);

            if (transactions.isEmpty()) {
                return filter == null
                        ? "Nenhuma transacao registrada ainda."
                        : "Nenhuma transacao na categoria " + filter.label() + ".";
            }

            return transactions.stream()
                    .map(t -> "- " + t.occurredAt() + " | " + t.description()
                            + " | " + (t.type() == TransactionType.EXPENSE ? "despesa" : "receita")
                            + " | " + formatMoney(t.amount())
                            + (t.category() == null ? "" : " | " + t.category().label()))
                    .collect(Collectors.joining("\n"));

        } catch (IllegalArgumentException exception) {
            return "Categoria invalida: " + categoria;
        }
    }

    @Tool(description = """
            Consulta o resumo do orcamento: saldo inicial, total de receitas,
            total de despesas, saldo atual e gasto por categoria.
            Use sempre que o usuario perguntar quanto dinheiro tem, quanto resta,
            qual o saldo, ou pedir um resumo dos gastos.
            """)
    public String consultarSaldo() {
        BalanceSummaryOutput summary = calculateBalanceSummaryUseCase.execute();

        StringBuilder result = new StringBuilder();
        result.append("Saldo inicial: ").append(formatMoney(summary.initialBalance())).append("\n");
        result.append("Total de receitas: ").append(formatMoney(summary.totalIncome())).append("\n");
        result.append("Total de despesas: ").append(formatMoney(summary.totalExpense())).append("\n");
        result.append("Saldo atual: ").append(formatMoney(summary.currentBalance())).append("\n");

        Map<Category, BigDecimal> byCategory = summary.expensesByCategory();
        if (byCategory.isEmpty()) {
            result.append("Nenhuma despesa registrada por categoria.");
        } else {
            result.append("Despesas por categoria:\n");
            byCategory.forEach((category, amount) ->
                    result.append("- ").append(category.label())
                            .append(": ").append(formatMoney(amount)).append("\n"));
        }

        return result.toString().trim();
    }

    // Aceita "350,50", "350.50", "1.234,56" e "R$ 350,50".
    private BigDecimal parseAmount(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("valor e obrigatorio");
        }

        String cleaned = raw.replace("R$", "")
                .replace(" ", "")
                .trim();

        // Formato brasileiro com separador de milhar: 1.234,56
        if (cleaned.contains(",") && cleaned.contains(".")) {
            cleaned = cleaned.replace(".", "").replace(",", ".");
        } else {
            // Virgula como decimal simples: 350,50
            cleaned = cleaned.replace(",", ".");
        }

        try {
            return new BigDecimal(cleaned);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("valor invalido: " + raw);
        }
    }

    private String formatMoney(BigDecimal amount) {
        return "R$ " + String.format("%,.2f", amount).replace(",", "X").replace(".", ",").replace("X", ".");
    }

    @Tool(description = """
            Retorna a data de hoje no formato YYYY-MM-DD.
            Use SEMPRE que precisar saber a data atual, antes de registrar
            uma transacao ou responder perguntas como "hoje", "este mes"
            ou "essa semana".
            """)
    public String dataDeHoje() {
        return LocalDate.now().toString();
    }
}