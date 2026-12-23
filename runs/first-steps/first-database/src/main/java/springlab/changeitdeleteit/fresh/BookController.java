package springlab.changeitdeleteit.fresh;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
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

    @GetMapping("/books")
    List<Book> all() {
        return books.findAll();
    }

    @PutMapping("/books/{id}")
    Book rename(@PathVariable long id, @RequestBody NewBook change) {
        return books.save(new Book(change.title()));
    }

    @DeleteMapping("/books/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable long id) {
        books.deleteById(id);
    }
}
