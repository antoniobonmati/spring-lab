package springlab.whatcananothertransactionsee;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import springlab.testing.Database;
import springlab.whatcananothertransactionsee.buildit.ReportRunner;
import springlab.whatcananothertransactionsee.buildit.SalesReport;
import springlab.whatcananothertransactionsee.buildit.Till;

/** Proves that the "Now build it" solution does what "You are done when" says. */
@ExtendWith(OutputCaptureExtension.class)
class BuildItTest {

    @Test
    void theReportReadsOneTotalTwice(CapturedOutput output) {
        new SpringApplicationBuilder(App.class, SalesReport.class, Till.class, ReportRunner.class)
                .run(Database.empty().settings(
                        "--spring.sql.init.mode=always",
                        "--spring.sql.init.schema-locations=classpath:sales-schema.sql"))
                .close();

        assertThat(output.getOut()).contains("total 10, then 10", "after the report: 15");
    }
}
