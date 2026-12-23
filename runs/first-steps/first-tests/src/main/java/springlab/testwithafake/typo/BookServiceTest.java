package springlab.testwithafake.typo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.Test;

class BookServiceTest {

    private final BookService service = new BookService(mock(BookRepository.class));

    @Test
    void addsANewTitle() {
        assertThat(service.add("Emma")).isTrue();
    }
}
