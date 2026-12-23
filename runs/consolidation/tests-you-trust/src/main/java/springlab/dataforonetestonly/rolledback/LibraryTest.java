package springlab.dataforonetestonly.rolledback;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import springlab.dataforonetestonly.Book;
import springlab.dataforonetestonly.BookRepository;

@SpringBootTest
@Transactional
class LibraryTest {

    @Autowired
    BookRepository books;

    @Test
    void addsABook() {
        books.save(new Book("Emma"));
        assertThat(books.count()).isEqualTo(1);
    }

    @Test
    void startsEmpty() {
        assertThat(books.count()).isZero();
    }
}
