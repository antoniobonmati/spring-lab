package springlab.arealdatabaseinatest;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import springlab.testing.VisitorTests;

/** What "In depth" says about H2 and about containers. */
class InDepthTest {

    private static final String POSTGRES_MODE =
            "--spring.datasource.url=jdbc:h2:mem:like-postgres;MODE=PostgreSQL;DB_CLOSE_DELAY=-1";

    @Test
    void h2sPostgresModeReadsOnConflictButDoesNotAbortTheTransaction() {
        var titles = List.of("Dune", "Emma", "Dune", "Ulysses");
        try (var app = start(springlab.arealdatabaseinatest.onconflict.LibraryApplication.class)) {
            assertThat(app.getBean(springlab.arealdatabaseinatest.onconflict.BookImport.class)
                    .add(titles)).isEqualTo(3);
        }
        try (var app = start(springlab.arealdatabaseinatest.catching.LibraryApplication.class)) {
            assertThat(app.getBean(springlab.arealdatabaseinatest.catching.BookImport.class)
                    .add(titles)).isEqualTo(3);
        }
    }

    private static org.springframework.context.ConfigurableApplicationContext start(Class<?> app) {
        var context = new SpringApplicationBuilder(app)
                .web(WebApplicationType.NONE)
                .run(POSTGRES_MODE);
        new ResourceDatabasePopulator(new ClassPathResource("db/books.sql"))
                .execute(context.getBean(DataSource.class));
        return context;
    }

    @Test
    void aStaticContainerIsStartedOnceForTheClass() {
        assertThat(VisitorTests.run(TwoTests.class))
                .hasSize(2)
                .allSatisfy(result -> assertThat(result.failure()).isEmpty());
        assertThat(TwoTests.SEEN).hasSize(2).doesNotContainNull();
        assertThat(TwoTests.SEEN.getFirst()).isEqualTo(TwoTests.SEEN.getLast());
    }

    @Testcontainers
    static class TwoTests {

        static final List<String> SEEN = new ArrayList<>();

        @Container
        static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17.12-alpine");

        @Test
        void first() {
            SEEN.add(postgres.getContainerId());
        }

        @Test
        void second() {
            SEEN.add(postgres.getContainerId());
        }
    }
}
