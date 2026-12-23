package springlab.onerowoneobject;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import springlab.onerowoneobject.buildit.PriceCheck;
import springlab.onerowoneobject.buildit.PriceRaiser;
import springlab.onerowoneobject.buildit.PriceRunner;
import springlab.testing.Database;

/** Proves that the "Now build it" solution does what "You are done when" says. */
@ExtendWith(OutputCaptureExtension.class)
class BuildItTest {

    @Test
    void theSecondReadSeesTheNewPrice(CapturedOutput output) {
        new SpringApplicationBuilder(App.class, PriceCheck.class, PriceRaiser.class, PriceRunner.class)
                .web(WebApplicationType.NONE)
                .run(Database.empty().settings("--spring.jpa.hibernate.ddl-auto=create"))
                .close();

        assertThat(output.getOut()).contains("first 10, again 12");
    }
}
