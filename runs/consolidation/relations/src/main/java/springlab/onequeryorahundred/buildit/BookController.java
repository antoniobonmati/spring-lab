package springlab.onequeryorahundred.buildit;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookController {

    record BookRow(String title, String author) {}

    private final BookRepository books;

    BookController(BookRepository books) {
        this.books = books;
    }

    @GetMapping("/books")
    List<BookRow> books() {
        return books.findAllWithAuthor()
                .stream()
                .map(book -> new BookRow(book.getTitle(), book.getAuthor().getName()))
                .toList();
    }
}
