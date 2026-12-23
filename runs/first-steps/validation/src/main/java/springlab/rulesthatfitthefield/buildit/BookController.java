package springlab.rulesthatfitthefield.buildit;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookController {

    @PostMapping("/books")
    String add(@Valid @RequestBody NewBook book) {
        return "Added " + book.title();
    }
}
