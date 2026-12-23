package springlab.whowaitsforwhom.buildit;

import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class BookRunner implements CommandLineRunner {

    private final LockedAuthor authors;
    private final NewBook books;

    BookRunner(LockedAuthor authors, NewBook books) {
        this.authors = authors;
        this.books = books;
    }

    @Override
    public void run(String... args) {
        authors.whileLocked(() -> {
            books.add("Emma");
            LoggerFactory.getLogger(BookRunner.class).info("book added while the author is locked");
        });
    }
}
