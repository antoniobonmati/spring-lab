package springlab.startonlythepartyoutest.buildit;

import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class BookService {

    private final Map<Long, Book> books = Map.of(1L, new Book(1, "Emma"));

    public Optional<Book> find(long id) {
        return Optional.ofNullable(books.get(id));
    }
}
