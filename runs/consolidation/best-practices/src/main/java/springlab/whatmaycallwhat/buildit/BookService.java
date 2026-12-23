package springlab.whatmaycallwhat.buildit;

import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class BookService {

    private final BookRepository books;

    public BookService(BookRepository books) {
        this.books = books;
    }

    public List<String> titles() {
        return books.titles();
    }
}
