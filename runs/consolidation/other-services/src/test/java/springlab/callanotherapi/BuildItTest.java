package springlab.callanotherapi;

import static org.assertj.core.api.Assertions.assertThat;
import static springlab.otherservices.Shop.get;

import java.util.List;
import org.junit.jupiter.api.Test;
import springlab.callanotherapi.buildit.BookApp;
import springlab.otherservices.Shop;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @Test
    void theBookComesWithThePriceTheOtherApplicationGives() {
        // The same project started twice, as the task says.
        try (var prices = Shop.start(List.of(BookApp.class), "prices.url=unused");
                var books = Shop.start(List.of(BookApp.class), "prices.url=" + Shop.url(prices))) {
            assertThat(get(books, "/books/1").body())
                    .isEqualTo("{\"title\":\"Dune\",\"price\":12}");
            assertThat(get(books, "/books/9").statusCode()).isEqualTo(404);
        }
    }
}
