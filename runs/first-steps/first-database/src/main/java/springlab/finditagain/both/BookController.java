package springlab.finditagain.both;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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
    Book add(@RequestBody NewBook newBook) {
        return books.save(new Book(newBook.title()));
    }

    @GetMapping("/books/{id}")
    ResponseEntity<Book> one(@PathVariable long id) {
        return ResponseEntity.of(books.findById(id));
    }
}
