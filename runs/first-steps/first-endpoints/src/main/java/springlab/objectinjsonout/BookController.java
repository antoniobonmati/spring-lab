package springlab.objectinjsonout;

import java.util.ArrayList;
import java.util.List;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookController {

    private final List<Book> books = new ArrayList<>();

    @PostMapping("/books")
    Book add(@RequestBody NewBook newBook) {
        var book = new Book(books.size() + 1, newBook.title(), newBook.pages());
        books.add(book);
        return book;
    }
}
