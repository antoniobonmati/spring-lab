package springlab.whatmaycallwhat.helper.web;

import java.util.List;
import springlab.whatmaycallwhat.helper.util.BookFinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookController {

    private final BookFinder finder;

    public BookController(BookFinder finder) {
        this.finder = finder;
    }

    @GetMapping("/books")
    List<String> search(@RequestParam String title) {
        return finder.titles(title);
    }
}
