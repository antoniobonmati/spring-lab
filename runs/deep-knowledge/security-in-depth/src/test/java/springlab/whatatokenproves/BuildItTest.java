package springlab.whatatokenproves;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import springlab.whatatokenproves.buildit.App;
import springlab.whatatokenproves.buildit.Tokens;

/** Proves that the "Now build it" solution does what "You are done when" says. */
@ExtendWith(OutputCaptureExtension.class)
class BuildItTest {

    @Test
    void onlyATokenForThisApiThatExpiresIsAccepted(CapturedOutput output) {
        new SpringApplicationBuilder(App.class, Tokens.class)
                .web(WebApplicationType.NONE)
                .run()
                .close();
        assertThat(output.getOut())
                .contains("books-api: accepted", "payroll-api: refused", "no expiry: refused")
                .doesNotContain("eyJ"); // no token in the log
    }
}
