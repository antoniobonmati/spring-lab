package springlab.receivejson;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import springlab.Web;

/** The page says that a refused body never reaches the method. */
@SpringBootTest(
        classes = RefusedBodyTest.App.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "server.address=127.0.0.1")
class RefusedBodyTest {

    @SpringBootConfiguration
    @EnableAutoConfiguration
    @Import(BookController.class)
    static class App {}

    @Autowired
    ConfigurableApplicationContext server;

    @MockitoSpyBean
    BookController controller;

    @Test
    void theMethodNeverRunsForARefusedBody() throws Exception {
        assertThat(Web.post(server, "/books", "application/json", "{\"title\":\"Emma\"}").statusCode())
                .isEqualTo(400);
        assertThat(Web.post(server, "/books", "application/json", "{\"title\":").statusCode())
                .isEqualTo(400);
        assertThat(Web.post(server, "/books", "text/plain", "Emma").statusCode()).isEqualTo(415);

        verify(controller, never()).add(any());
    }
}
