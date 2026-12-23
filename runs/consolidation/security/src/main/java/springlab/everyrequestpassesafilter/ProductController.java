package springlab.everyrequestpassesafilter;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class ProductController {

    @GetMapping("/products")
    List<String> all() {
        return List.of("Mug");
    }

    @GetMapping("/products/{id}")
    String one(@PathVariable long id) {
        if (id != 1) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return "Mug";
    }
}
