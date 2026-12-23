package springlab.dataforonetestonly;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import springlab.testing.VisitorTests;

/** What "In depth" says about rolling back. */
class InDepthTest {

    private static final AtomicReference<Thread> SERVING = new AtomicReference<>();

    @Test
    void theServerWorksInAnotherThread() {
        passes(ARealRequest.class);
    }

    @Test
    void mockMvcStaysInTheTestsThreadSoItRollsBack() {
        passes(AMockRequest.class);
    }

    @Test
    void aDataTestRollsBackOnItsOwn() {
        passes(RollsBack.class);
    }

    @Test
    void generatedNumbersDoNotRollBack() {
        passes(Numbers.class);
    }

    private static void passes(Class<?> probe) {
        assertThat(VisitorTests.run(probe))
                .allSatisfy(result -> assertThat(result.failure()).isEmpty());
    }

    @TestConfiguration
    static class WhoServes implements WebMvcConfigurer {
        @Override
        public void addInterceptors(InterceptorRegistry registry) {
            registry.addInterceptor(new HandlerInterceptor() {
                @Override
                public boolean preHandle(jakarta.servlet.http.HttpServletRequest request,
                        jakarta.servlet.http.HttpServletResponse response, Object handler) {
                    SERVING.set(Thread.currentThread());
                    return true;
                }
            });
        }
    }

    @SpringBootTest(webEnvironment = RANDOM_PORT, properties = "server.address=127.0.0.1")
    @Import(WhoServes.class)
    static class ARealRequest {
        @Autowired
        BookRepository books;

        @LocalServerPort
        int port;

        @Test
        void isServedElsewhere() {
            RestClient.create("http://127.0.0.1:" + port)
                    .post().uri("/books").body("Emma").retrieve().toBodilessEntity();
            assertThat(SERVING.get()).isNotNull().isNotSameAs(Thread.currentThread());
            books.deleteAll();
        }
    }

    @SpringBootTest
    @AutoConfigureMockMvc
    @Import(WhoServes.class)
    @Transactional
    @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
    static class AMockRequest {
        @Autowired
        MockMvcTester mvc;

        @Autowired
        BookRepository books;

        @Test
        @Order(1)
        void adds() {
            assertThat(mvc.post().uri("/books").content("Emma").contentType("text/plain"))
                    .hasStatus(201);
            assertThat(SERVING.get()).isSameAs(Thread.currentThread());
        }

        @Test
        @Order(2)
        void findsNothing() {
            assertThat(books.count()).isZero();
        }
    }

    @DataJpaTest
    @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
    static class RollsBack {
        @Autowired
        BookRepository books;

        @Test
        @Order(1)
        void adds() {
            books.save(new Book("Emma"));
            assertThat(books.count()).isEqualTo(1);
        }

        @Test
        @Order(2)
        void findsNothing() {
            assertThat(books.count()).isZero();
        }
    }

    @DataJpaTest
    @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
    static class Numbers {
        static long first;

        @Autowired
        BookRepository books;

        @Test
        @Order(1)
        void takesANumber() {
            first = books.save(new Book("Emma")).getId();
        }

        @Test
        @Order(2)
        void getsAHigherOneAlthoughTheRowIsGone() {
            assertThat(books.count()).isZero();
            assertThat(books.save(new Book("Emma")).getId()).isGreaterThan(first);
        }
    }
}
