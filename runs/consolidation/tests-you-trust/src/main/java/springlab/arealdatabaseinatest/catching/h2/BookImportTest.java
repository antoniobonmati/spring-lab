package springlab.arealdatabaseinatest.catching.h2;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;
import springlab.arealdatabaseinatest.catching.BookImport;

@SpringBootTest
@Sql("/db/books.sql")
class BookImportTest {

    @Autowired
    BookImport books;

    @Test
    void addsEachTitleOnce() {
        int added = books.add(List.of("Dune", "Emma", "Dune", "Ulysses"));

        assertThat(added).isEqualTo(3);
    }
}
