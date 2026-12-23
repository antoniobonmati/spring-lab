package springlab.whatmaycallwhat.data;

import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class BookRepository {

    public record Book(String title, boolean published) {}

    public List<Book> findByTitle(String part) {
        return List.of(new Book("Dune", true), new Book("Dune, the unfinished draft", false))
                .stream()
                .filter(book -> book.title().contains(part))
                .toList();
    }
}
