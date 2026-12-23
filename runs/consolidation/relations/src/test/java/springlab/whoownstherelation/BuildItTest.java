package springlab.whoownstherelation;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import springlab.relations.Database;
import springlab.whoownstherelation.buildit.BookApp;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @Test
    void thePostedReviewIsReadBackAndItsRowNamesTheBook() throws Exception {
        Database database = Database.empty();
        try (var app = new SpringApplicationBuilder(BookApp.class)
                        .run(database.settings("whoownstherelation/buildit"));
                var http = HttpClient.newHttpClient()) {
            URI reviews = URI.create("http://127.0.0.1:"
                    + app.getEnvironment().getProperty("local.server.port")
                    + "/books/1/reviews");

            var posted = http.send(
                    HttpRequest.newBuilder(URI.create(reviews + "?text=Sharp"))
                            .POST(HttpRequest.BodyPublishers.noBody())
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            var read = http.send(
                    HttpRequest.newBuilder(reviews).build(), HttpResponse.BodyHandlers.ofString());

            assertThat(posted.statusCode()).isEqualTo(201);
            assertThat(read.body()).isEqualTo("[\"Sharp\"]");
            assertThat(database.sql().sql("select book_id from review").query(Long.class).single())
                    .isEqualTo(1);
        }
    }
}
