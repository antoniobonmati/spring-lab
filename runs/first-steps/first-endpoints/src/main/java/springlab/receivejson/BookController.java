package springlab.receivejson;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookController {

    @PostMapping("/books")
    String add(@RequestBody Book book) {
        return "Got " + book.title() + ", " + book.pages() + " pages";
    }
}
