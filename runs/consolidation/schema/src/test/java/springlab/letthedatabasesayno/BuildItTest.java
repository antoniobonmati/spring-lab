package springlab.letthedatabasesayno;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import springlab.testing.Database;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    private static final String[] FOLDERS = {"migration", "letthedatabasesayno/buildit"};

    @Test
    void theSecondBookingOfASeatAnswers409() throws Exception {
        Database database = Database.empty();
        try (var app = new SpringApplicationBuilder(SignUpApp.class, BookingController.class)
                        .run(database.connection(FOLDERS));
                var http = HttpClient.newHttpClient()) {
            var post = HttpRequest.newBuilder(address(app.getEnvironment().getProperty("local.server.port")))
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();

            assertThat(http.send(post, HttpResponse.BodyHandlers.discarding()).statusCode())
                    .isEqualTo(201);
            assertThat(http.send(post, HttpResponse.BodyHandlers.discarding()).statusCode())
                    .isEqualTo(409);
            assertThat(database.sql().sql("select seat from booking").query(String.class).list())
                    .containsExactly("A1");
        }
    }

    @Test
    void itHoldsWhenBothBookAtTheSameMoment() throws Exception {
        Database database = Database.empty();
        try (var app = new SpringApplicationBuilder(SignUpApp.class, BookingController.class)
                .run(database.connection(FOLDERS))) {
            var race = LetTheDatabaseSayNoTest.twice(
                    database,
                    "booking",
                    address(app.getEnvironment().getProperty("local.server.port")));

            assertThat(race.run().statuses()).containsExactly(201, 409);
            assertThat(race.run().rows()).isEqualTo(1);
        }
    }

    private static URI address(String port) {
        return URI.create("http://127.0.0.1:" + port + "/bookings?seat=A1");
    }
}
