package springlab.testwithafake.asks;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import springlab.testwithafake.library.Book;
import springlab.testwithafake.library.BookRepository;
import springlab.testwithafake.library.BookService;

class BookServiceTest {

    private final BookRepository books = mock(BookRepository.class);
    private final BookService service = new BookService(books);

    @Test
    void savesANewTitle() {
        service.add("Emma");

        verify(books).save(any(Book.class));
    }
}
