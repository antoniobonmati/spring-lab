package springlab.oneplaceforerrors;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookController {

    @GetMapping("/books/{id}")
    String book(@PathVariable int id) {
        if (id != 1) {
            throw new NotFoundException("There is no book " + id);
        }
        return "Emma";
    }
}
