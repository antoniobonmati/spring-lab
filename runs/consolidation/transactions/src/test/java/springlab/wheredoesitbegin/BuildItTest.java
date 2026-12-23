package springlab.wheredoesitbegin;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import springlab.transactions.Database;
import springlab.wheredoesitbegin.buildit.ImportApp;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @Test
    void oneBadTitleImportsNothingAndGoodOnesImportAll() throws Exception {
        Database database = Database.empty();
        try (var app = new SpringApplicationBuilder(ImportApp.class)
                        .run(database.settings("wheredoesitbegin/buildit"));
                var http = HttpClient.newHttpClient()) {
            String root = "http://127.0.0.1:"
                    + app.getEnvironment().getProperty("local.server.port") + "/books/import";

            assertThat(post(http, root + "?title=Emma&title=")).isEqualTo(500);
            assertThat(books(database)).isZero();

            assertThat(post(http, root + "?title=Emma&title=Ulysses")).isEqualTo(200);
            assertThat(books(database)).isEqualTo(2);
        }
    }

    private static int post(HttpClient http, String address) throws Exception {
        return http.send(
                        HttpRequest.newBuilder(URI.create(address))
                                .POST(HttpRequest.BodyPublishers.noBody())
                                .build(),
                        HttpResponse.BodyHandlers.discarding())
                .statusCode();
    }

    private static int books(Database database) {
        return database.sql().sql("select count(*) from book").query(Integer.class).single();
    }
}
