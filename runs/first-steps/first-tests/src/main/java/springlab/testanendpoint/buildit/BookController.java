package springlab.testanendpoint.buildit;

import java.util.Map;
import java.util.Optional;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookController {

    private final Map<Integer, Book> books = Map.of(1, new Book(1, "Emma"));

    @GetMapping("/books/{id}")
    ResponseEntity<Book> book(@PathVariable int id) {
        return ResponseEntity.of(Optional.ofNullable(books.get(id)));
    }
}
