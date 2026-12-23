package springlab.testwhomayenter.kept.probe;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest
@AutoConfigureMockMvc
public class AccountProbe {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    UserDetailsService accounts;

    @Test
    @WithMockUser(username = "nobody-of-that-name", roles = "ADMIN")
    void aMockUserNeedsNoAccount() {
        assertThatThrownBy(() -> accounts.loadUserByUsername("nobody-of-that-name"))
                .isInstanceOf(UsernameNotFoundException.class);
        assertThat(mvc.delete().uri("/books/1").with(csrf())).hasStatus(204);
    }

    @Test
    void nobodySignedInGets401() {
        assertThat(mvc.delete().uri("/books/1").with(csrf())).hasStatus(401);
    }
}
