package springlab.onepageatatime.buildit;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookController {

    private final BookRepository books;

    BookController(BookRepository books) {
        this.books = books;
    }

    @GetMapping("/books")
    List<Book> books(@RequestParam(defaultValue = "0") long after) {
        return books.findFirst3ByIdGreaterThanOrderById(after);
    }
}
