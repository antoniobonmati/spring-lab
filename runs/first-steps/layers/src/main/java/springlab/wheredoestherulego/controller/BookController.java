package springlab.wheredoestherulego.controller;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class BookController {

    private final BookRepository books;

    BookController(BookRepository books) {
        this.books = books;
    }

    @PostMapping("/books")
    @ResponseStatus(HttpStatus.CREATED)
    void add(@RequestBody NewBook newBook) {
        if (books.existsByTitle(newBook.title())) { // the rule
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
        books.save(new Book(newBook.title()));
    }

    @GetMapping("/books")
    List<Book> all() {
        return books.findAll();
    }
}
