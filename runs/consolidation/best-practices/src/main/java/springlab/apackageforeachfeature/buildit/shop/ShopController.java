package springlab.apackageforeachfeature.buildit.shop;

import java.util.List;
import springlab.apackageforeachfeature.buildit.books.BookService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ShopController {

    private final BookService books;

    public ShopController(BookService books) {
        this.books = books;
    }

    @GetMapping("/shop/books")
    List<String> books() {
        return books.titles();
    }
}
