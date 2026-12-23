package springlab.testanendpoint.broken;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookController {

    private final Map<Integer, Book> books = Map.of(1, new Book(1, "Emma"));

    @GetMapping("/books/{id}")
    Book book(@PathVariable int id) {
        return books.get(String.valueOf(id));
    }
}
