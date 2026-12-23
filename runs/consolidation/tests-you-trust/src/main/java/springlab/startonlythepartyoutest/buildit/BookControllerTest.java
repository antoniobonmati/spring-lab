package springlab.startonlythepartyoutest.buildit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@WebMvcTest(BookController.class)
class BookControllerTest {

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    BookService books;

    @Test
    void aBookComesWithItsTitle() {
        when(books.find(1)).thenReturn(Optional.of(new Book(1, "Emma")));

        assertThat(mvc.get().uri("/books/1")).hasStatusOk()
                .bodyText().contains("Emma");
    }

    @Test
    void anUnknownBookIs404() {
        when(books.find(99)).thenReturn(Optional.empty());

        assertThat(mvc.get().uri("/books/99")).hasStatus(404);
    }
}
