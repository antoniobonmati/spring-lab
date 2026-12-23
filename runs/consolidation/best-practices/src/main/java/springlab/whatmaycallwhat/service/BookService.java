package springlab.whatmaycallwhat.service;

import java.util.List;
import springlab.whatmaycallwhat.data.BookRepository;
import springlab.whatmaycallwhat.data.BookRepository.Book;
import org.springframework.stereotype.Service;

@Service
public class BookService {

    private final BookRepository books;

    public BookService(BookRepository books) {
        this.books = books;
    }

    /** A visitor sees published books and no others. */
    public List<String> search(String part) {
        return books.findByTitle(part).stream()
                .filter(Book::published)
                .map(Book::title)
                .toList();
    }
}
