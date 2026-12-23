package springlab.onetomany.buildit;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookService {

    private final BookRepository books;

    BookService(BookRepository books) {
        this.books = books;
    }

    @Transactional(readOnly = true)
    public BookPage page(long id) {
        Book book = books.findById(id).orElseThrow();
        List<String> reviews = book.getReviews()
                .stream()
                .map(Review::getText)
                .sorted()
                .toList();
        return new BookPage(book.getTitle(), reviews);
    }
}
