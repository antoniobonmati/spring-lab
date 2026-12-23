package springlab.whatdidthestarterbring;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookController {

    record Book(String title, int pages) {}

    @GetMapping("/book")
    Book book() {
        return new Book("Dune", 412);
    }
}
