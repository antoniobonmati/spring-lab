package springlab.oneplaceforerrors;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AuthorController {

    @GetMapping("/authors/{id}")
    String author(@PathVariable int id) {
        if (id != 1) {
            throw new NotFoundException("There is no author " + id);
        }
        return "Austen";
    }
}
