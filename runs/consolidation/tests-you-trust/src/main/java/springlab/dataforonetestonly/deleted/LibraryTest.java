package springlab.dataforonetestonly.deleted;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.web.client.RestClient;
import springlab.dataforonetestonly.BookRepository;

@SpringBootTest(webEnvironment = RANDOM_PORT,
        properties = "server.address=127.0.0.1")
class LibraryTest {

    @Autowired
    BookRepository books;

    @LocalServerPort
    int port;

    @BeforeEach
    void emptyTheTable() {
        books.deleteAll();
    }

    @Test
    void addsABook() {
        RestClient.create("http://127.0.0.1:" + port)
                .post().uri("/books").body("Emma")
                .retrieve().toBodilessEntity();
        assertThat(books.count()).isEqualTo(1);
    }

    @Test
    void startsEmpty() {
        assertThat(books.count()).isZero();
    }
}
