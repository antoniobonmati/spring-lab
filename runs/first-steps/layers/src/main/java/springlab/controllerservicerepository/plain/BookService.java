package springlab.controllerservicerepository.plain;

import java.util.List;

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
