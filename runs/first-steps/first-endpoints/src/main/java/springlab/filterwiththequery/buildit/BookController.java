package springlab.filterwiththequery.buildit;

import java.util.List;
import springlab.filterwiththequery.Book;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookController {

    private final List<Book> books = List.of(
            new Book("Emma", "Austen"),
            new Book("Kindred", "Butler"),
            new Book("Persuasion", "Austen"));

    @GetMapping("/books")
    List<String> books(@RequestParam(defaultValue = "10") int limit) {
        return books.stream()
                .limit(limit)
                .map(Book::title)
                .toList();
    }
}
