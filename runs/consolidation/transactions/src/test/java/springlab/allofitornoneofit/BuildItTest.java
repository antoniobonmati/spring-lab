package springlab.allofitornoneofit;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import springlab.allofitornoneofit.buildit.LibraryApp;
import springlab.transactions.Database;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @Test
    void aLoanThatFailsHalfwayLeavesTheBookFree() throws Exception {
        Database database = Database.empty();
        try (var app = new SpringApplicationBuilder(LibraryApp.class)
                        .run(database.settings("allofitornoneofit/buildit"));
                var http = HttpClient.newHttpClient()) {
            var response = http.send(
                    HttpRequest.newBuilder(URI.create("http://127.0.0.1:"
                                    + app.getEnvironment().getProperty("local.server.port")
                                    + "/loans?book=1&member=Cleo"))
                            .POST(HttpRequest.BodyPublishers.noBody())
                            .build(),
                    HttpResponse.BodyHandlers.discarding());

            assertThat(response.statusCode()).isEqualTo(500);
            assertThat(database.sql().sql("select count(*) from book where borrower is null")
                            .query(Integer.class)
                            .single())
                    .isEqualTo(1);
        }
    }
}
