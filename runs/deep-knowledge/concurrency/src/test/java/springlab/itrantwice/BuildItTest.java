package springlab.itrantwice;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import springlab.itrantwice.buildit.App;
import springlab.itrantwice.buildit.Report;
import springlab.testing.Database;

/** Proves that the "Now build it" solution does what "You are done when" says. */
@ExtendWith(OutputCaptureExtension.class)
class BuildItTest {

    @Test
    void oneOfTwoCopiesSendsTheReportOnce(CapturedOutput output) {
        Database database = Database.empty();
        try (var a = Copies.start(database, App.class, Report.class);
                var b = Copies.start(database, App.class, Report.class)) {
            for (int firing = 0; firing < 2; firing++) {
                Copies.fire(a).join();
                Copies.fire(b).join();
            }
        }
        assertThat(output.getOut().split("report sent", -1)).hasSize(2);
    }
}
