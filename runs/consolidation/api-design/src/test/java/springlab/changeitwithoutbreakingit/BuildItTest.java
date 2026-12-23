package springlab.changeitwithoutbreakingit;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import springlab.changeitwithoutbreakingit.buildit.BookApp;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @Test
    void anOldClientKeepsItsAnswerAndANewOneGetsTheNewShape() throws Exception {
        try (var app = Shop.start(BookApp.class, null, Shop.HEADER_AND_DEFAULT)) {
            assertThat(Shop.get(app, "/books/1", null).body())
                    .isEqualTo("{\"title\":\"Dune\",\"author\":\"Frank Herbert\"}");
            assertThat(Shop.get(app, "/books/1", "2").body())
                    .isEqualTo("{\"title\":\"Dune\",\"authors\":[\"Frank Herbert\"]}");
        }
    }
}
