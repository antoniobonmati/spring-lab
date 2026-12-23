package springlab.namesforresources.buildit;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/books")
public class BookController {

    record Book(long id, String title) {}

    record NewBook(String title) {}

    private final Map<Long, Book> books = new ConcurrentHashMap<>(Map.of(1L, new Book(1, "Dune")));
    private final AtomicLong ids = new AtomicLong(1);

    @GetMapping
    List<Book> all() {
        return List.copyOf(books.values());
    }

    @GetMapping("/{id}")
    Book one(@PathVariable long id) {
        Book book = books.get(id);
        if (book == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return book;
    }

    @PostMapping
    ResponseEntity<Book> add(@RequestBody NewBook request) {
        Book book = new Book(ids.incrementAndGet(), request.title());
        books.put(book.id(), book);
        return ResponseEntity.created(URI.create("/books/" + book.id())).body(book);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable long id) {
        books.remove(id);
    }
}
