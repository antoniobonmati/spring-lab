package springlab.whatdoestheapishow.view;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookController {

    private final BookRepository books;

    BookController(BookRepository books) {
        this.books = books;
    }

    @GetMapping("/books/{id}")
    ResponseEntity<BookView> one(@PathVariable long id) {
        return ResponseEntity.of(books.findById(id)
                .map(book -> new BookView(book.getId(), book.getTitle())));
    }
}
