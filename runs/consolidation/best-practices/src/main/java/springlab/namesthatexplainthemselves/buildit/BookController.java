package springlab.namesthatexplainthemselves.buildit;

import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookController {

    private final Map<String, List<String>> booksByWriter =
            Map.of("Herbert", List.of("Dune"), "Le Guin", List.of("The Dispossessed"));

    @GetMapping("/books")
    List<String> booksBy(@RequestParam("author") String writerName) {
        return booksByWriter.getOrDefault(writerName, List.of());
    }
}
