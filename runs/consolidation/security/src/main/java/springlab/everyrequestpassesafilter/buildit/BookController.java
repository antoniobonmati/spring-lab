package springlab.everyrequestpassesafilter.buildit;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class BookController {

    @GetMapping("/books")
    List<String> all() {
        return List.of("Dune");
    }

    @GetMapping("/books/{id}")
    String one(@PathVariable long id) {
        if (id != 1) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return "Dune";
    }
}
