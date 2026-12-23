package springlab.documentitfromthecode;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import springlab.documentitfromthecode.buildit.BookApp;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @Test
    void theDocumentListsTheAnswersOfOneBook() throws Exception {
        try (var app = Shop.start(List.of(BookApp.class))) {
            assertThat(Shop.get(app, "/books/99").statusCode()).isEqualTo(404);
            assertThat(Shop.promises(Shop.document(app)))
                    .containsEntry("/books/{id}", List.of("200", "404"));
        }
    }
}
