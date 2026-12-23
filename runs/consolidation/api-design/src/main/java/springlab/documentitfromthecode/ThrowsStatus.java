package springlab.documentitfromthecode;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/products")
public class ThrowsStatus {

    @GetMapping
    List<Product> all() {
        return List.of(new Product(1, "Mug"));
    }

    @GetMapping("/{id}")
    Product one(@PathVariable long id) {
        if (id != 1) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return new Product(1, "Mug");
    }
}
