package springlab.testwithafake.library;

import org.springframework.stereotype.Service;

@Service
public class BookService {

    private final BookRepository books;

    public BookService(BookRepository books) {
        this.books = books;
    }

    public boolean add(String title) {
        if (books.existsByTitle(title)) {
            return false;
        }
        books.save(new Book(title));
        return true;
    }

    public long count() {
        return books.count();
    }
}
