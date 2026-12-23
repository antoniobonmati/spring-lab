package springlab.thousandsofrows;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.groups.Tuple.tuple;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import springlab.testing.Database;
import springlab.thousandsofrows.buildit.App;
import springlab.thousandsofrows.buildit.TicketImport;
import springlab.thousandsofrows.buildit.TicketRepository;

/** Proves that the "Now build it" solution does what "You are done when" says. */
@ExtendWith(OutputCaptureExtension.class)
class BuildItTest {

    static final String PROPERTIES = "spring.jpa.properties.hibernate.jdbc.batch_size=50\n"
            + "spring.jpa.properties.hibernate.generate_statistics=true\n"
            + "logging.level.org.hibernate.session.metrics=debug";

    @Test
    void aThousandTicketsTakeTwentyBatchesAndNoSelect(CapturedOutput output) {
        String[] properties = PROPERTIES.lines().map(line -> "--" + line).toArray(String[]::new);
        try (var app = ThousandsOfRowsTest.start(
                Database.empty(), App.class, new Class<?>[] {TicketImport.class}, properties)) {
            // The runner ran at startup: run the same import again, now that calls are counted.
            app.getBean(TicketRepository.class).deleteAllInBatch();
            Calls.clear();
            app.getBean(TicketImport.class).run();

            assertThat(ThousandsOfRowsTest.statements(Calls.MADE))
                    .extracting(ThousandsOfRowsTest.Statement::rows, ThousandsOfRowsTest.Statement::calls)
                    .containsExactly(tuple(50, 20));
        }
        assertThat(output.getOut()).contains("ns executing 20 JDBC batches", "ns executing 0 JDBC statements");
    }
}
