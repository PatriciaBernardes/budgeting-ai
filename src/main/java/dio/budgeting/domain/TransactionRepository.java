package dio.budgeting.domain;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Contrato de persistencia de transacoes.
 *
 * Esta interface mora no dominio e nao conhece JPA, SQL nem Spring Data.
 * A implementacao (Etapa 3) fica em infrastructure/persistence e e quem
 * sabe que existe uma tabela. Consequencia pratica: os casos de uso rodam
 * em teste com um mapa em memoria, sem banco e sem contexto Spring.
 *
 * Nao ha metodo de soma aqui de proposito. Somar receitas e despesas e regra
 * de negocio, entao fica no caso de uso. Se virasse SUM no SQL, a regra
 * ficaria espalhada entre Java e banco, e testar ficaria mais dificil.
 */
public interface TransactionRepository {

    Transaction save(Transaction transaction);

    Optional<Transaction> findById(TransactionId id);

    List<Transaction> findAll();

    List<Transaction> findByCategory(Category category);

    List<Transaction> findByPeriod(LocalDate startInclusive, LocalDate endInclusive);
}