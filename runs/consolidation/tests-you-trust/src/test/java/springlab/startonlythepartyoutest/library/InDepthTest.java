package springlab.startonlythepartyoutest.library;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockingDetails;

import java.util.concurrent.atomic.AtomicInteger;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationStartedEvent;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.context.event.EventListener;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import springlab.testing.VisitorTests;

/** What "In depth" says about starting part of an application. */
class InDepthTest {

    private static final AtomicInteger STARTED = new AtomicInteger();

    @Test
    void aDataTestStartsTheOtherEnd() {
        assertThat(VisitorTests.run(DataProbe.class))
                .allSatisfy(result -> assertThat(result.failure()).isEmpty());
    }

    @Test
    void aStandInAlsoReplacesARealBeanOfTheWholeApplication() {
        assertThat(VisitorTests.run(WholeWithStandIn.class))
                .allSatisfy(result -> assertThat(result.failure()).isEmpty());
    }

    @Test
    void anApplicationIsKeptForTestsSetUpTheSameWay() {
        STARTED.set(0);
        VisitorTests.run(First.class);
        VisitorTests.run(SameSetUp.class);
        assertThat(STARTED.get()).isEqualTo(1);
        VisitorTests.run(WithAStandIn.class);
        assertThat(STARTED.get()).isEqualTo(2);
    }

    /** Rolls back after each test too: "Data for one test only" shows what that means. */
    @DataJpaTest
    static class DataProbe {
        @Autowired
        ApplicationContext app;

        @Test
        void look() {
            assertThat(app.getBeansOfType(BookRepository.class)).hasSize(1);
            assertThat(app.getBeansOfType(DataSource.class)).hasSize(1);
            assertThat(app.getBeansOfType(BookService.class)).isEmpty();
            assertThat(app.getBeansOfType(BookController.class)).isEmpty();
        }
    }

    @SpringBootTest
    static class WholeWithStandIn {
        @MockitoBean
        BookRepository repository;

        @Autowired
        ApplicationContext app;

        @Test
        void look() {
            assertThat(app.getBeansOfType(BookRepository.class)).hasSize(1);
            assertThat(mockingDetails(app.getBean(BookRepository.class)).isMock()).isTrue();
        }
    }

    @TestConfiguration
    static class Counter {
        @EventListener(ApplicationStartedEvent.class)
        void started() {
            STARTED.incrementAndGet();
        }
    }

    @SpringBootTest(properties = "library.name=kept")
    @Import(Counter.class)
    static class First {
        @Test
        void runs() {}
    }

    @SpringBootTest(properties = "library.name=kept")
    @Import(Counter.class)
    static class SameSetUp {
        @Test
        void runs() {}
    }

    @SpringBootTest(properties = "library.name=kept")
    @Import(Counter.class)
    static class WithAStandIn {
        @MockitoBean
        BookService books;

        @Test
        void runs() {}
    }
}
