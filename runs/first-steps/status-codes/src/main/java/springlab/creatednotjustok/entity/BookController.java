package springlab.creatednotjustok.entity;

import java.net.URI;
import java.util.HashMap;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import springlab.creatednotjustok.Book;
import springlab.creatednotjustok.NewBook;

@RestController
public class BookController {

    private final Map<Integer, Book> books = new HashMap<>();

    @PostMapping("/books")
    ResponseEntity<Book> add(@RequestBody NewBook newBook) {
        var book = new Book(books.size() + 1, newBook.title());
        books.put(book.id(), book);
        var address = URI.create("/books/" + book.id());
        return ResponseEntity.created(address).body(book);
    }

    @GetMapping("/books/{id}")
    Book book(@PathVariable int id) {
        return books.get(id);
    }
}
