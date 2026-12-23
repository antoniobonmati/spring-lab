package springlab.creatednotjustok.plain;

import java.util.HashMap;
import java.util.Map;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import springlab.creatednotjustok.Book;
import springlab.creatednotjustok.NewBook;

@RestController
public class BookController {

    private final Map<Integer, Book> books = new HashMap<>();

    @PostMapping("/books")
    Book add(@RequestBody NewBook newBook) {
        var book = new Book(books.size() + 1, newBook.title());
        books.put(book.id(), book);
        return book;
    }
}
