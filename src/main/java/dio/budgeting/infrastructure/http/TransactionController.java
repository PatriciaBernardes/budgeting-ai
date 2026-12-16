package dio.budgeting.infrastructure.http;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import dio.budgeting.application.ListTransactionsByCategoryUseCase;
import dio.budgeting.application.PersistTransactionUseCase;
import dio.budgeting.application.output.TransactionOutput;
import dio.budgeting.domain.Category;
import dio.budgeting.infrastructure.http.dto.TransactionRequest;
import jakarta.validation.Valid;

/**
 * Adaptador HTTP das transacoes.
 *
 * Responsabilidade unica: traduzir HTTP para caso de uso e de volta. Nao ha
 * regra de negocio aqui. Se aparecer um if de validacao neste arquivo, a
 * regra esta no lugar errado.
 */
@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final PersistTransactionUseCase persistTransactionUseCase;
    private final ListTransactionsByCategoryUseCase listTransactionsUseCase;

    public TransactionController(PersistTransactionUseCase persistTransactionUseCase,
                                ListTransactionsByCategoryUseCase listTransactionsUseCase) {
        this.persistTransactionUseCase = persistTransactionUseCase;
        this.listTransactionsUseCase = listTransactionsUseCase;
    }

    /**
     * 201 Created com Location apontando para o recurso. Devolver 201 e nao
     * 200 e o que diferencia "criei" de "processei": o cliente sabe que um
     * novo recurso existe sem precisar reconsultar a lista.
     */
    @PostMapping
    public ResponseEntity<TransactionOutput> create(@Valid @RequestBody TransactionRequest request) {
        TransactionOutput output = persistTransactionUseCase.execute(request.toInput());

        return ResponseEntity
                .created(URI.create("/api/transactions/" + output.id()))
                .body(output);
    }

    /**
     * Categoria como parametro opcional. Ausente significa "todas".
     * O valor chega pelo nome do enum (ALIMENTACAO) ou pelo rotulo
     * (alimentacao), porque TransactionType.fromLabel e Category.fromLabel
     * aceitam os dois formatos. Isso importa na Etapa 7, quando a IA monta a
     * URL a partir de texto livre do usuario.
     */
    @GetMapping
    public List<TransactionOutput> list(@RequestParam(required = false) String category) {
        Category filter = category == null || category.isBlank()
                ? null
                : Category.fromLabel(category);

        return listTransactionsUseCase.execute(filter);
    }
}