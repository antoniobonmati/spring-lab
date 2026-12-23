package springlab.startonlythepartyoutest.library.standin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import springlab.startonlythepartyoutest.library.BookController;
import springlab.startonlythepartyoutest.library.BookService;
import springlab.startonlythepartyoutest.library.NoSuchBook;

@WebMvcTest(BookController.class)
class BookControllerTest {

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    BookService books;

    @Test
    void anUnknownBookIs404() {
        when(books.find(99)).thenThrow(new NoSuchBook());

        assertThat(mvc.get().uri("/books/99")).hasStatus(404);
    }
}
