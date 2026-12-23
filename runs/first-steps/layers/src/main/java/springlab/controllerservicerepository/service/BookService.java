package springlab.controllerservicerepository.service;

import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class BookService {

    private final BookRepository books;

    BookService(BookRepository books) {
        this.books = books;
    }

    public Book add(String title) {
        return books.save(new Book(title.strip()));
    }

    public List<Book> all() {
        return books.findAll();
    }
}
