package springlab.testanendpoint.buildit;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest
@AutoConfigureMockMvc
class BookControllerTest {

    @Autowired
    MockMvcTester mvc;

    @Test
    void findsBookOne() {
        assertThat(mvc.get().uri("/books/1"))
                .hasStatusOk()
                .bodyText().contains("Emma");
    }

    @Test
    void saysWhenThereIsNoBook() {
        assertThat(mvc.get().uri("/books/99")).hasStatus(404);
    }
}
