package springlab.avaluefromthepath;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookController {

    @GetMapping("/books/{id}")
    String book(@PathVariable int id) {
        return "Book number " + id;
    }
}
