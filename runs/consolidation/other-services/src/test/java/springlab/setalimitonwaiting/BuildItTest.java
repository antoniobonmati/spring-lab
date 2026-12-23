package springlab.setalimitonwaiting;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import springlab.otherservices.Shop;
import springlab.setalimitonwaiting.buildit.BookApp;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @Test
    void theShopGivesUpOnASlowPageAndSaysSo() {
        // The solution calls its own slow address; here a second copy plays that part.
        try (var slow = Shop.start(List.of(BookApp.class), "prices.url=unused");
                var app = Shop.start(List.of(BookApp.class),
                        "prices.url=" + Shop.url(slow),
                        "spring.http.clients.read-timeout=1s")) {
            assertThat(Shop.get(app, "/books/1").statusCode()).isEqualTo(503);
        }
    }
}
