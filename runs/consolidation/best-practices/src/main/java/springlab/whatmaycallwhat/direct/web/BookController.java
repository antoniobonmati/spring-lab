package springlab.whatmaycallwhat.direct.web;

import java.util.List;
import springlab.whatmaycallwhat.data.BookRepository;
import springlab.whatmaycallwhat.data.BookRepository.Book;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookController {

    private final BookRepository books;

    public BookController(BookRepository books) {
        this.books = books;
    }

    @GetMapping("/books")
    List<String> search(@RequestParam String title) {
        return books.findByTitle(title).stream().map(Book::title).toList();
    }
}
