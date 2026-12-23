package springlab.bornuseddestroyed;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Proves that the "Now build it" solution does what "You are done when" says. */
@ExtendWith(OutputCaptureExtension.class)
class BuildItTest {

    @Configuration
    static class StepOne {
        @Bean
        ReportFile reportFile() {
            return new ReportFile();
        }
    }

    @Test
    void step1AsAPlainBeanTheFileIsClosed(CapturedOutput output) {
        new AnnotationConfigApplicationContext(StepOne.class).close();
        assertThat(output.getOut()).contains("closed");
    }

    @Test
    void step2WithAnEmptyDestroyMethodItStaysOpen(CapturedOutput output) {
        new AnnotationConfigApplicationContext(ReportConfig.class).close();
        assertThat(output.getOut()).doesNotContain("closed");
    }
}
