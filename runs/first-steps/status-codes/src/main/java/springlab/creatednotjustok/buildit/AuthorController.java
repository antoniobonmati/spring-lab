package springlab.creatednotjustok.buildit;

import java.net.URI;
import java.util.HashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AuthorController {

    record NewAuthor(String name) {}

    record Author(int id, String name) {}

    private final Map<Integer, Author> authors = new HashMap<>();
    private int lastId;

    @PostMapping("/authors")
    ResponseEntity<Author> add(@RequestBody NewAuthor newAuthor) {
        var author = new Author(++lastId, newAuthor.name());
        authors.put(author.id(), author);
        var address = URI.create("/authors/" + author.id());
        return ResponseEntity.created(address).body(author);
    }

    @DeleteMapping("/authors/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void remove(@PathVariable int id) {
        authors.remove(id);
    }
}
