package springlab.testwithafake.counts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.Test;
import springlab.testwithafake.library.Book;
import springlab.testwithafake.library.BookRepository;
import springlab.testwithafake.library.BookService;

class BookServiceTest {

    private final BookRepository books = mock(BookRepository.class);
    private final BookService service = new BookService(books);

    @Test
    void keepsTheBook() {
        service.add("Emma");

        assertThat(service.count()).isEqualTo(1);
    }
}
