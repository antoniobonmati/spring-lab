package springlab.whatmaycallwhat.helper.util;

import java.util.List;
import springlab.whatmaycallwhat.data.BookRepository;
import springlab.whatmaycallwhat.data.BookRepository.Book;
import org.springframework.stereotype.Component;

@Component
public class BookFinder {

    private final BookRepository books;

    public BookFinder(BookRepository books) {
        this.books = books;
    }

    public List<String> titles(String part) {
        return books.findByTitle(part).stream().map(Book::title).toList();
    }
}
