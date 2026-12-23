package springlab.testwithafake.typo;

public class BookService {

    private final BookRepository books;

    public BookService(BookRepository books) {
        this.books = books;
    }

    public boolean add(String title) {
        if (books.existsByTitel(title)) {
            return false;
        }
        books.save(new Book(title));
        return true;
    }
}
