package springlab.callanotherapi.buildit;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** The other side: run the project a second time, on port 8081. */
@RestController
public class PriceController {

    @GetMapping("/prices/{id}")
    Map<String, Integer> price(@PathVariable long id) {
        if (id != 1) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return Map.of("price", 12);
    }
}
