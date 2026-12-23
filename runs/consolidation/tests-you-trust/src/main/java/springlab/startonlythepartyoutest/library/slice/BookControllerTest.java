package springlab.startonlythepartyoutest.library.slice;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import springlab.startonlythepartyoutest.library.BookController;

@WebMvcTest(BookController.class)
class BookControllerTest {

    @Autowired
    MockMvcTester mvc;

    @Test
    void anUnknownBookIs404() {
        assertThat(mvc.get().uri("/books/99")).hasStatus(404);
    }
}
