package springlab.onetomany;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import springlab.onetomany.buildit.BookApp;
import springlab.relations.Database;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @Test
    void theBookAndItsReviewsAreAnsweredWithOpenInViewOff() throws Exception {
        try (var app = new SpringApplicationBuilder(BookApp.class)
                        .run(Database.empty()
                                .settings("onetomany/buildit", "--spring.jpa.open-in-view=false"));
                var http = HttpClient.newHttpClient()) {
            var response = http.send(
                    HttpRequest.newBuilder(URI.create("http://127.0.0.1:"
                                    + app.getEnvironment().getProperty("local.server.port")
                                    + "/books/1"))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());

            assertThat(response.statusCode()).isEqualTo(200);
            assertThat(response.body())
                    .isEqualTo("{\"title\":\"Emma\",\"reviews\":[\"Funny\",\"Sharp\"]}");
        }
    }
}
