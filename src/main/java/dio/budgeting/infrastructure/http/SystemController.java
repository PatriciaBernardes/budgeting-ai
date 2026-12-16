package dio.budgeting.infrastructure.http;

import java.time.Instant;
import java.util.Map;

import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint de fumaca (smoke test).
 *
 * Nao pertence ao dominio de orcamento: existe para provar que o Tomcat
 * subiu, que o Spring registrou o controller e que a injecao de dependencia
 * funciona. Por isso mora em infrastructure/http, o mesmo lugar dos demais
 * adaptadores HTTP.
 */
@RestController
@RequestMapping("/api/system")
public class SystemController {

    private final Environment environment;

    // Injecao por construtor: dependencia explicita e testavel sem reflection.
    public SystemController(Environment environment) {
        this.environment = environment;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
                "aplicacao", environment.getProperty("spring.application.name", "budgeting-ai"),
                "status", "UP",
                "java", System.getProperty("java.version"),
                "horario", Instant.now().toString()
        );
    }
}