package springlab.startonlythepartyoutest.buildit;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookController {

    private final BookService books;

    BookController(BookService books) {
        this.books = books;
    }

    @GetMapping("/books/{id}")
    ResponseEntity<Book> one(@PathVariable long id) {
        return ResponseEntity.of(books.find(id));
    }
}
