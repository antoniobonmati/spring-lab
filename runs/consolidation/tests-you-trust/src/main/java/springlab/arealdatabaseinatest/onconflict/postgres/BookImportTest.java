package springlab.arealdatabaseinatest.onconflict.postgres;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.jdbc.Sql;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import springlab.arealdatabaseinatest.onconflict.BookImport;

@SpringBootTest
@Testcontainers
@Sql("/db/books.sql")
class BookImportTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:17.12-alpine");

    @Autowired
    BookImport books;

    @Test
    void addsEachTitleOnce() {
        int added = books.add(List.of("Dune", "Emma", "Dune", "Ulysses"));

        assertThat(added).isEqualTo(3);
    }
}
