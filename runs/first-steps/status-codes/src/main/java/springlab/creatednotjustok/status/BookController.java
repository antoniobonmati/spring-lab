package springlab.creatednotjustok.status;

import java.util.HashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import springlab.creatednotjustok.Book;
import springlab.creatednotjustok.NewBook;

@RestController
public class BookController {

    private final Map<Integer, Book> books = new HashMap<>();

    @PostMapping("/books")
    @ResponseStatus(HttpStatus.CREATED)
    Book add(@RequestBody NewBook newBook) {
        var book = new Book(books.size() + 1, newBook.title());
        books.put(book.id(), book);
        return book;
    }
}
