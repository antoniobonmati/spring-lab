package springlab.apackageforeachfeature;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import springlab.apackageforeachfeature.buildit.BookApp;
import springlab.bestpractices.Javac;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @Test
    void theShopAsksTheServiceAndCannotReachTheRepository(@TempDir Path folder) throws Exception {
        assertThat(Shop.get(BookApp.class, "/shop/books")).isEqualTo("[\"Dune\"]");

        Path source = Files.writeString(folder.resolve("Peek.java"), """
                package springlab.apackageforeachfeature.buildit.shop;

                import springlab.apackageforeachfeature.buildit.books.BookRepository;

                class Peek {
                    BookRepository books;
                }
                """);
        assertThat(Javac.compile(source, folder))
                .anyMatch(complaint -> complaint.contains("is not public"));
    }
}
