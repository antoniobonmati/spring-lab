package springlab.onlytheownermayedit;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import springlab.onlytheownermayedit.buildit.BookApp;
import springlab.security.Client;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @Test
    void onlyTheOwnerReadsADraft() throws Exception {
        String ana = UUID.randomUUID().toString();
        String ben = UUID.randomUUID().toString();
        try (var app = new SpringApplicationBuilder(BookApp.class)
                .run("--server.address=127.0.0.1", "--server.port=0",
                        "--ana.password=" + ana, "--ben.password=" + ben)) {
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
