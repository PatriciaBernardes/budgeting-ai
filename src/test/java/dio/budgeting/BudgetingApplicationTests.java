package dio.budgeting;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * O contexto carrega.
 *
 * A chave falsa no properties e proposital: o Spring AI cria o cliente do
 * provedor na inicializacao e recusa chave vazia. Com uma string qualquer o
 * bean e criado e o contexto sobe, sem nenhuma chamada de rede.
 */
@SpringBootTest(properties = "spring.ai.google.genai.api-key=chave-de-teste")
class BudgetingApplicationTests {

    @Test
    void contextoCarrega() {
    }
}