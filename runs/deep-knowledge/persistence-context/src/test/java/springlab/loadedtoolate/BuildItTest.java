package springlab.loadedtoolate;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import springlab.loadedtoolate.buildit.App;
import springlab.loadedtoolate.buildit.OwnerCheck;
import springlab.loadedtoolate.buildit.OwnerRunner;
import springlab.testing.Database;
import springlab.testing.SqlLog;

/** Proves that the "Now build it" solution does what "You are done when" says. */
@ExtendWith(OutputCaptureExtension.class)
class BuildItTest {

    @Test
    void bothWaysAreTrueAndTheIdsAreComparedWithoutLoading(CapturedOutput output) {
        SqlLog.clear();
        new SpringApplicationBuilder(App.class, OwnerCheck.class, OwnerRunner.class, SqlLog.class)
                .web(WebApplicationType.NONE)
                .run(Database.empty().settings("--spring.jpa.hibernate.ddl-auto=create"))
                .close();

        assertThat(output.getOut()).contains("inside: true true, after: true");
        // One read of the customer to sign in, one for the comparisons inside, none after.
        assertThat(SqlLog.statements()).filteredOn(sql -> sql.startsWith("select") && sql.contains("from customer"))
                .hasSize(2);
    }
}
