package springlab.moveittoasettingsfile.buildit;

import java.util.List;
import java.util.stream.Stream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookController {

    private final int limit;

    BookController(@Value("${books.limit:10}") int limit) {
        this.limit = limit;
    }

    @GetMapping("/books")
    List<String> books() {
        return Stream.of("Emma", "Persuasion", "Dune").limit(limit).toList();
    }
}
