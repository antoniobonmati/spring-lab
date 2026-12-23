package springlab.itisnotthere.optional;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import springlab.itisnotthere.Book;

@RestController
public class BookController {

    private final Map<Integer, Book> books = new HashMap<>(Map.of(
            1, new Book(1, "Emma"),
            2, new Book(2, "Dune")));

    @GetMapping("/books/{id}")
    ResponseEntity<Book> book(@PathVariable int id) {
        return ResponseEntity.of(Optional.ofNullable(books.get(id)));
    }
}
