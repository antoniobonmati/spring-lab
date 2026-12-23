package springlab.twopeopleeditthesamerow.buildit;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookController {

    /** A request without a version is refused: it cannot be null. */
    record BookForm(String title, long version) {}

    private final BookRepository books;

    BookController(BookRepository books) {
        this.books = books;
    }

    @PutMapping("/books/{id}")
    void save(@PathVariable long id, @RequestBody BookForm form) {
        books.save(new Book(id, form.title(), form.version()));
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    void somebodyElseSavedFirst() {}
}
