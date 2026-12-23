package springlab.everyrequestpassesafilter;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import springlab.everyrequestpassesafilter.buildit.BookApp;
import springlab.security.Client;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @Test
    void readingBooksIsOpenAndTheRestIsClosed() throws Exception {
        try (var app = Client.start(BookApp.class)) {
            assertThat(Client.send(app, "GET", "/books").statusCode()).isEqualTo(200);
            assertThat(Client.send(app, "GET", "/books/1").statusCode()).isEqualTo(200);
            assertThat(Client.send(app, "GET", "/books/99").statusCode()).isEqualTo(404);
            assertThat(Client.send(app, "GET", "/admin").statusCode()).isEqualTo(401);
        }
    }
}
