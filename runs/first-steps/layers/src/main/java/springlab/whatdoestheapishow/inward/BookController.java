package springlab.whatdoestheapishow.inward;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookController {

    private final BookRepository books;

    BookController(BookRepository books) {
        this.books = books;
    }

    @PostMapping("/books")
    Book add(@RequestBody Book book) { // not for a project: the page says why
        return books.save(book);
    }
}
