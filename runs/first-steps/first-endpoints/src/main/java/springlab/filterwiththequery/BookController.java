package springlab.filterwiththequery;

import java.util.List;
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
    List<String> books(@RequestParam String author) {
        return books.stream()
                .filter(book -> book.author().equals(author))
                .map(Book::title)
                .toList();
    }
}
