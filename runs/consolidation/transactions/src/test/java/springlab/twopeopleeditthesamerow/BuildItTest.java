package springlab.twopeopleeditthesamerow;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import springlab.transactions.Database;
import springlab.twopeopleeditthesamerow.buildit.BookApp;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @Test
    void theSecondSaveOfTheSameVersionAnswers409() throws Exception {
        Database database = Database.empty();
        try (var app = new SpringApplicationBuilder(BookApp.class)
                        .run(database.settings("twopeopleeditthesamerow/buildit"));
                var http = HttpClient.newHttpClient()) {
            URI book = URI.create("http://127.0.0.1:"
                    + app.getEnvironment().getProperty("local.server.port") + "/books/1");

            assertThat(put(http, book, "{\"title\":\"Emma, annotated\",\"version\":0}"))
                    .isEqualTo(200);
            assertThat(put(http, book, "{\"title\":\"Persuasion\",\"version\":0}"))
                    .isEqualTo(409);
            assertThat(database.sql().sql("select title from book").query(String.class).single())
                    .isEqualTo("Emma, annotated");
            assertThat(put(http, book, "{\"title\":\"Persuasion\"}")).isEqualTo(400);
        }
    }

    private static int put(HttpClient http, URI address, String json) throws Exception {
        return http.send(
                        HttpRequest.newBuilder(address)
                                .header("Content-Type", "application/json")
                                .PUT(HttpRequest.BodyPublishers.ofString(json))
                                .build(),
                        HttpResponse.BodyHandlers.discarding())
                .statusCode();
    }
}
