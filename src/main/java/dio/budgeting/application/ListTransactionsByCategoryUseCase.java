package dio.budgeting.application;

import java.util.List;

import org.springframework.stereotype.Service;

import dio.budgeting.application.output.TransactionOutput;
import dio.budgeting.domain.Category;
import dio.budgeting.domain.TransactionRepository;

/**
 * Lista transacoes, opcionalmente filtradas por categoria.
 *
 * Categoria nula significa "todas". Foi decidido assim, em vez de dois
 * metodos, porque o modelo de IA escolhe entre opcoes e nao lida bem com a
 * obrigacao de saber se o filtro existe. Na Etapa 7 o tool calling expoe
 * exatamente este metodo.
 */
@Service
public class ListTransactionsByCategoryUseCase {

    private final TransactionRepository transactionRepository;

    public ListTransactionsByCategoryUseCase(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    public List<TransactionOutput> execute(Category category) {
        var transactions = category == null
                ? transactionRepository.findAll()
                : transactionRepository.findByCategory(category);

        return transactions.stream()
                .map(TransactionOutput::from)
                .toList();
    }
}