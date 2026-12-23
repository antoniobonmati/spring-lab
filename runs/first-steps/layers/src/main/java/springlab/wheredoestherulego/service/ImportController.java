package springlab.wheredoestherulego.service;

import java.util.List;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ImportController {

    private final BookService books;

    ImportController(BookService books) {
        this.books = books;
    }

    @PostMapping("/imports")
    Imported add(@RequestBody List<String> titles) {
        int added = 0;
        for (String title : titles) {
            if (books.add(title)) {
                added++;
            }
        }
        return new Imported(added);
    }
}
