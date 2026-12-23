package springlab.changeitwithoutbreakingit.buildit;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/books/1")
public class BookController {

    record OneAuthor(String title, String author) {}

    record ManyAuthors(String title, List<String> authors) {}

    @GetMapping(version = "1")
    OneAuthor oldBook() {
        return new OneAuthor("Dune", "Frank Herbert");
    }

    @GetMapping(version = "2")
    ManyAuthors book() {
        return new ManyAuthors("Dune", List.of("Frank Herbert"));
    }
}
