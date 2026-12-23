package springlab.startonlythepartyoutest.library;

import org.springframework.stereotype.Service;

@Service
public class BookService {

    private final BookRepository books;

    BookService(BookRepository books) {
        this.books = books;
    }

    public Book find(long id) {
        return books.findById(id).orElseThrow(NoSuchBook::new);
    }
}
