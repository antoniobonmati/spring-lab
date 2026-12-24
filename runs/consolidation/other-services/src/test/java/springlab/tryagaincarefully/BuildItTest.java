package springlab.tryagaincarefully;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import springlab.otherservices.Shop;
import springlab.tryagaincarefully.buildit.BookApp;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @Test
    void aRetriedOrderCountsOnceAndASecondOrderCountsToo() {
        // The solution calls its own supplier address; here a second copy plays that part.
        try (var supplier = Shop.start(List.of(BookApp.class), "supplier.url=unused");
                var app = Shop.start(List.of(BookApp.class),
                        "supplier.url=" + Shop.url(supplier))) {
            // The supplier loses its first two answers: three tries, one order.
            assertThat(Shop.post(app, "/books/1/order").statusCode()).isEqualTo(200);
            assertThat(Shop.get(supplier, "/supplier/orders").body()).isEqualTo("1");

            // The same book, ordered again: a second order, not a try of the first.
            assertThat(Shop.post(app, "/books/1/order").statusCode()).isEqualTo(200);
            assertThat(Shop.get(supplier, "/supplier/orders").body()).isEqualTo("2");
        }
    }
}
