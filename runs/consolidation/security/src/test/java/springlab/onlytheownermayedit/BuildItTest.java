package springlab.onlytheownermayedit;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import springlab.onlytheownermayedit.buildit.BookApp;
import springlab.security.Client;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @Test
    void onlyTheOwnerReadsADraft() throws Exception {
        String ana = UUID.randomUUID().toString();
        String ben = UUID.randomUUID().toString();
        try (var app = Client.startWithVariables(
                BookApp.class, Map.of("ANA_PASSWORD", ana, "BEN_PASSWORD", ben))) {
            assertThat(Client.send(
                                    app, "GET", "/drafts/1",
                                    "Authorization", Client.basic("ana", ana))
                            .statusCode())
                    .isEqualTo(200);
            assertThat(Client.send(
                                    app, "GET", "/drafts/1",
                                    "Authorization", Client.basic("ben", ben))
                            .statusCode())
                    .isEqualTo(403);
        }
    }
}
