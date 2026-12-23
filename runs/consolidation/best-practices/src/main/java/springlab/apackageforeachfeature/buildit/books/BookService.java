package springlab.apackageforeachfeature.buildit.books;

import java.util.List;
import org.springframework.stereotype.Service;

/** The one public door to the books. */
@Service
public class BookService {

    private final BookRepository books;

    BookService(BookRepository books) {
        this.books = books;
    }

    public List<String> titles() {
        return books.titles();
    }
}
