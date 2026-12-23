package springlab.logwhathelps.buildit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class BookController {

    private static final Logger log = LoggerFactory.getLogger(BookController.class);

    @PostMapping("/books/{id}/order")
    void order(@PathVariable int id) {
        try {
            takeFromTheShelf();
        } catch (IllegalStateException failure) {
            // Which book, and the exception itself as the last argument.
            log.error("Could not order book {}", id, failure);
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
    }

    private void takeFromTheShelf() {
        throw new IllegalStateException("no copies left");
    }
}
