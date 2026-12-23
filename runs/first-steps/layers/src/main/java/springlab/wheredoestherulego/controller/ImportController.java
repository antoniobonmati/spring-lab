package springlab.wheredoestherulego.controller;

import java.util.List;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ImportController {

    private final BookRepository books;

    ImportController(BookRepository books) {
        this.books = books;
    }

    @PostMapping("/imports")
    Imported add(@RequestBody List<String> titles) {
        for (String title : titles) {
            books.save(new Book(title));
        }
        return new Imported(titles.size());
    }
}
