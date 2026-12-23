package springlab.testwhomayenter.kept.probe;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import springlab.testwhomayenter.kept.BookController;
import springlab.testwhomayenter.kept.SecurityRules;

@WebMvcTest(BookController.class)
@Import(SecurityRules.class)
public class ImportedSliceProbe {

    @Autowired
    MockMvcTester mvc;

    @Test
    @WithMockUser(username = "ben", roles = "USER")
    void benIsRefusedByTheRule() {
        assertThat(mvc.delete().uri("/books/1").with(csrf())).hasStatus(403);
    }
}
