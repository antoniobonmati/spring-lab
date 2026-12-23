package springlab.wheredoestherulego.buildit;

import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class BookService {

    private final BookRepository books;

    BookService(BookRepository books) {
        this.books = books;
    }

    /** False when the library already has the title. */
    public boolean add(String title) {
        if (books.existsByTitleIgnoreCase(title)) { // the rule
            return false;
        }
        books.save(new Book(title));
        return true;
    }

    public List<Book> all() {
        return books.findAll();
    }
}
