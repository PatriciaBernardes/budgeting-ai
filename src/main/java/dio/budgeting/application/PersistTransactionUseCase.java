package dio.budgeting.application;

import org.springframework.stereotype.Service;

import dio.budgeting.application.input.PersistTransactionInput;
import dio.budgeting.application.output.TransactionOutput;
import dio.budgeting.domain.Transaction;
import dio.budgeting.domain.TransactionRepository;

/**
 * Grava uma nova transacao.
 *
 * Responsabilidade unica: transformar um pedido em transacao de dominio e
 * persistir. Nao valida, porque a validacao e do dominio; nao calcula saldo,
 * porque isso e outro caso de uso.
 *
 * @Service e aceitavel aqui: application e a camada que orquestra, entao
 * conhecer o container do Spring e legitimo. O que nao pode acontecer e
 * anotacao de framework em domain, e la continua limpo.
 */
@Service
public class PersistTransactionUseCase {

    private final TransactionRepository transactionRepository;

    public PersistTransactionUseCase(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    public TransactionOutput execute(PersistTransactionInput input) {
        // A fabrica do dominio e quem valida e gera o id. O caso de uso nao
        // repete regra nenhuma, apenas coordena.
        Transaction transaction = Transaction.register(
                input.description(),
                input.amount(),
                input.type(),
                input.category(),
                input.occurredAt());

        Transaction saved = transactionRepository.save(transaction);
        return TransactionOutput.from(saved);
    }
}