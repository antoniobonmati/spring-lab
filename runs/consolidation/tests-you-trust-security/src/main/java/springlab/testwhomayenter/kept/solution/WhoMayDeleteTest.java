package springlab.testwhomayenter.kept.solution;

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
class WhoMayDeleteTest {

    @Autowired
    MockMvcTester mvc;

    @Test
    void somebodyWhoIsNotSignedInGets401() {
        assertThat(mvc.delete().uri("/books/1").with(csrf()))
                .hasStatus(401);
    }

    @Test
    @WithMockUser(username = "ben", roles = "USER")
    void aUserGets403() {
        assertThat(mvc.delete().uri("/books/1").with(csrf()))
                .hasStatus(403);
    }

    @Test
    @WithMockUser(username = "ana", roles = "ADMIN")
    void anAdminDeletes() {
        assertThat(mvc.delete().uri("/books/1").with(csrf()))
                .hasStatus(204);
    }
}
