package springlab.itisnotthere.buildit;

import java.util.HashMap;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import springlab.itisnotthere.Book;

@RestController
public class BookController {

    private final Map<Integer, Book> books = new HashMap<>(Map.of(
            1, new Book(1, "Emma"),
            2, new Book(2, "Dune")));

    @DeleteMapping("/books/{id}")
    ResponseEntity<Void> delete(@PathVariable int id) {
        if (books.remove(id) == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.noContent().build();
    }
}
