package springlab.filterwiththequery.optional;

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
    List<String> books(@RequestParam(required = false) String author) {
        return books.stream()
                .filter(book -> author == null || book.author().equals(author))
                .map(Book::title)
                .toList();
    }
}
