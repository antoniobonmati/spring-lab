package springlab.testwhomayenter.removed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest
@AutoConfigureMockMvc
class DeleteBookTest {

    @Autowired
    MockMvcTester mvc;

    @Test
    @WithMockUser(username = "ben", roles = "USER")
    void benMayNotDelete() {
        assertThat(mvc.delete().uri("/books/1"))
                .hasStatus(403);
    }

    @Test
    @WithMockUser(username = "ben", roles = "USER")
    void benMayNotDeleteWithAToken() {
        assertThat(mvc.delete().uri("/books/1").with(csrf()))
                .hasStatus(403);
    }
}
