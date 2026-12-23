package springlab.loadonlywhatyoushow;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import springlab.loadonlywhatyoushow.buildit.BookApp;
import springlab.relations.Database;
import springlab.relations.SqlLog;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @Test
    void theListOfBooksNeverSelectsTheSummary() throws Exception {
        try (var app = new SpringApplicationBuilder(BookApp.class)
                        .run(Database.empty().settings("loadonlywhatyoushow/buildit"));
                var http = HttpClient.newHttpClient()) {
            SqlLog.clear();
            var response = http.send(
                    HttpRequest.newBuilder(URI.create("http://127.0.0.1:"
                                    + app.getEnvironment().getProperty("local.server.port")
                                    + "/books"))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());

            assertThat(response.body()).isEqualTo(
                    "[{\"id\":1,\"title\":\"Emma\"},{\"id\":2,\"title\":\"Ficciones\"}]");
            assertThat(SqlLog.statements())
                    .singleElement()
                    .asString()
                    .contains("title")
                    .doesNotContain("summary");
        }
    }
}
