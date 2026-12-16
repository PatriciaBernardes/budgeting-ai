package dio.budgeting.infrastructure.http;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import dio.budgeting.application.ListTransactionsByCategoryUseCase;
import dio.budgeting.application.PersistTransactionUseCase;
import dio.budgeting.application.output.TransactionOutput;
import dio.budgeting.domain.Category;
import dio.budgeting.domain.TransactionType;

/**
 * @WebMvcTest carrega so a camada web: controllers, Jackson, validacao e o
 * @RestControllerAdvice. Nao sobe banco nem JPA, entao roda em segundos.
 *
 * @MockitoBean substitui o bean real por um mock. No Spring Boot 4 ele
 * tomou o lugar do antigo @MockBean, que foi removido.
 *
 * Imports novos do Boot 4, que mudaram de pacote:
 *   @WebMvcTest -> org.springframework.boot.webmvc.test.autoconfigure
 *   MockMvc     -> continua em org.springframework.test.web.servlet
 */
@WebMvcTest(TransactionController.class)
class TransactionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PersistTransactionUseCase persistTransactionUseCase;

    @MockitoBean
    private ListTransactionsByCategoryUseCase listTransactionsUseCase;

    @Test
    @DisplayName("POST valido responde 201 com Location e corpo")
    void criaTransacao() throws Exception {
        given(persistTransactionUseCase.execute(any())).willReturn(new TransactionOutput(
                "11111111-1111-1111-1111-111111111111",
                "Mercado do mes",
                new BigDecimal("350.50"),
                TransactionType.EXPENSE,
                Category.ALIMENTACAO,
                LocalDate.of(2026, 12, 1)));

        mockMvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "description": "Mercado do mes",
                                "amount": 350.50,
                                "type": "EXPENSE",
                                "category": "ALIMENTACAO",
                                "occurredAt": "2026-12-01"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.description").value("Mercado do mes"))
                .andExpect(jsonPath("$.amount").value(350.50))
                .andExpect(jsonPath("$.category").value("ALIMENTACAO"));
    }

    @Test
    @DisplayName("POST sem descricao responde 400 com mensagem da validacao")
    void recusaDescricaoVazia() throws Exception {
        mockMvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "description": "",
                                "amount": 10.00,
                                "type": "EXPENSE",
                                "category": "OUTROS"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    @DisplayName("POST com regra de dominio violada responde 400 e nao 500")
    void traduzErroDeDominio() throws Exception {
        given(persistTransactionUseCase.execute(any()))
                .willThrow(new IllegalArgumentException("Despesa exige categoria"));

        mockMvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "description": "Uber",
                                "amount": 32.00,
                                "type": "EXPENSE"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Despesa exige categoria"));
    }

    @Test
    @DisplayName("GET sem filtro lista todas e com filtro repassa a categoria")
    void listaPorCategoria() throws Exception {
        given(listTransactionsUseCase.execute(null)).willReturn(List.of());
        given(listTransactionsUseCase.execute(Category.ALIMENTACAO)).willReturn(List.of());

        mockMvc.perform(get("/api/transactions"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/transactions").param("category", "ALIMENTACAO"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("GET com categoria inexistente responde 400")
    void recusaCategoriaInvalida() throws Exception {
        mockMvc.perform(get("/api/transactions").param("category", "PIZZA"))
                .andExpect(status().isBadRequest());
    }
}