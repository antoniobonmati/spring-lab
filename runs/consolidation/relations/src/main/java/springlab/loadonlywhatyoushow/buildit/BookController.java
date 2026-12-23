package springlab.loadonlywhatyoushow.buildit;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookController {

    private final BookRepository books;

    BookController(BookRepository books) {
        this.books = books;
    }

    @GetMapping("/books")
    List<BookTitle> books() {
        return books.findAllByOrderByTitle();
    }
}
