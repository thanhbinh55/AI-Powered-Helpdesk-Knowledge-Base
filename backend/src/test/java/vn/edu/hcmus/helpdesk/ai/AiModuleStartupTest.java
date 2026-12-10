package vn.edu.hcmus.helpdesk.ai;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import vn.edu.hcmus.helpdesk.ai.application.AISuggestionApplicationService;
import vn.edu.hcmus.helpdesk.ai.infrastructure.MockLLMProviderAdapter;
import vn.edu.hcmus.helpdesk.identity.port.UserPrincipalPort;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The AI module must start before Ticket and Knowledge register their TicketContextProvider and
 * KnowledgeRetriever beans, so merging it does not stop the application from booting on main.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = ".+")
@Import({AISuggestionApplicationService.class, MockLLMProviderAdapter.class})
class AiModuleStartupTest {
    @Autowired
    private AISuggestionApplicationService service;
    @MockBean
    private UserPrincipalPort principals;

    @Test
    void startsWithoutTicketAndKnowledgeProviders() {
        assertThat(service).isNotNull();
    }
}
