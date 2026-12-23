package springlab.onepageatatime;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import springlab.onepageatatime.buildit.BookApp;
import springlab.testing.Database;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @Test
    void noBookIsMissedWhenOneIsDeletedBetweenTwoPages() throws Exception {
        Database database = Database.empty();
        try (var app = new SpringApplicationBuilder(BookApp.class)
                        .run(database.settings("onepageatatime/buildit"));
                var http = HttpClient.newHttpClient()) {
            String books = "http://127.0.0.1:"
                    + app.getEnvironment().getProperty("local.server.port") + "/books";

            assertThat(get(http, books))
                    .contains("Dune", "Emma", "Ivanhoe")
                    .doesNotContain("Kim");
            database.sql().sql("delete from book where id = 2").update();
            assertThat(get(http, books + "?after=3"))
                    .contains("Kim", "Lorna Doone", "Middlemarch");
        }
    }

    private static String get(HttpClient http, String address) throws Exception {
        var response = http.send(
                HttpRequest.newBuilder(URI.create(address)).build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);
        return response.body();
    }
}
