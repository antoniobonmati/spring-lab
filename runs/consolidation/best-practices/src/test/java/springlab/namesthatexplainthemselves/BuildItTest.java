package springlab.namesthatexplainthemselves;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import springlab.namesthatexplainthemselves.buildit.BookController;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @Test
    void theRequestSaysAuthorWhateverTheCodeCallsIt() throws Exception {
        try (var app = Shop.start(ShopApp.class, BookController.class)) {
            assertThat(Shop.get(app, "/books?author=Herbert").body()).isEqualTo("[\"Dune\"]");
        }
    }
}
