package springlab.testwithafake.told;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import springlab.testwithafake.library.Book;
import springlab.testwithafake.library.BookRepository;
import springlab.testwithafake.library.BookService;

class BookServiceTest {

    private final BookRepository books = mock(BookRepository.class);
    private final BookService service = new BookService(books);

    @Test
    void refusesATitleItHas() {
        when(books.existsByTitle("Emma")).thenReturn(true);

        assertThat(service.add("Emma")).isFalse();
        verify(books, never()).save(any(Book.class));
    }
}
