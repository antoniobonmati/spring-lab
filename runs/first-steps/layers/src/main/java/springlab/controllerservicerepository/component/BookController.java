package springlab.controllerservicerepository.component;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookController {

    private final BookService books;

    BookController(BookService books) {
        this.books = books;
    }

    @PostMapping("/books")
    Book add(@RequestBody NewBook newBook) {
        return books.add(newBook.title());
    }

    @GetMapping("/books")
    List<Book> all() {
        return books.all();
    }
}
