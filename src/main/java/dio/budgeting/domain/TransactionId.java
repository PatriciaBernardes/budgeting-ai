package dio.budgeting.domain;

import java.util.Objects;
import java.util.UUID;

/**
 * Identificador tipado de transacao.
 *
 * Por que nao usar UUID direto em todo lugar: um metodo save(UUID) aceita
 * qualquer UUID, inclusive um id de usuario passado por engano. Com
 * TransactionId, o compilador recusa. O repositorio do curso chama isso de
 * "strong typed identifier" e o beneficio e seguranca em tempo de compilacao.
 */
public record TransactionId(UUID value) {

    // Bloco compacto do record: roda antes de os campos serem atribuidos.
    public TransactionId {
        Objects.requireNonNull(value, "TransactionId nao pode ser nulo");
    }

    public static TransactionId newId() {
        return new TransactionId(UUID.randomUUID());
    }

    // Usado para reconstruir o id que veio do banco ou de um JSON.
    public static TransactionId from(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Identificador nao pode ser vazio");
        }
        return new TransactionId(UUID.fromString(raw));
    }

    @Override
    public String toString() {
        return value.toString();
    }
}