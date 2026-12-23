package springlab.onequeryorahundred;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import springlab.onequeryorahundred.buildit.BookApp;
import springlab.relations.Database;
import springlab.relations.SqlLog;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @Test
    void threeBooksByThreeAuthorsTakeOneQuery() throws Exception {
        try (var app = new SpringApplicationBuilder(BookApp.class)
                        .run(Database.empty().settings("onequeryorahundred/buildit"));
                var http = HttpClient.newHttpClient()) {
            SqlLog.clear();
            var response = http.send(
                    HttpRequest.newBuilder(URI.create("http://127.0.0.1:"
                                    + app.getEnvironment().getProperty("local.server.port")
                                    + "/books"))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());

            assertThat(response.statusCode()).isEqualTo(200);
            assertThat(response.body()).contains("Austen", "Borges", "Calvino");
            assertThat(SqlLog.statements()).hasSize(1);
        }
    }
}
