package springlab.itisnotthere.thrown;

import java.util.HashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import springlab.itisnotthere.Book;

@RestController
public class BookController {

    private final Map<Integer, Book> books = new HashMap<>(Map.of(
            1, new Book(1, "Emma"),
            2, new Book(2, "Dune")));

    @GetMapping("/books/{id}")
    Book book(@PathVariable int id) {
        Book book = books.get(id);
        if (book == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "There is no book " + id);
        }
        return book;
    }
}
