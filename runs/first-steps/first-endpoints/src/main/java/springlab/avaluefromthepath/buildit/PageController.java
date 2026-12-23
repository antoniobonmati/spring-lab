package springlab.avaluefromthepath.buildit;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PageController {

    @GetMapping("/books/{id}/pages/{page}")
    String page(@PathVariable int id, @PathVariable int page) {
        return "Book " + id + ", page " + page;
    }
}
