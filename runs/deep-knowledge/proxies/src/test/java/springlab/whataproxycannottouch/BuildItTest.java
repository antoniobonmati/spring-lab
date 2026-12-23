package springlab.whataproxycannottouch;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import springlab.whataproxycannottouch.fixed.CurrencyRunner;
import springlab.whataproxycannottouch.fixed.PriceList;

/** Proves that the "Now build it" solution does what "You are done when" says. */
@ExtendWith(OutputCaptureExtension.class)
class BuildItTest {

    @Test
    void withoutFinalTheRunnerReadsTheValue(CapturedOutput output) {
        new SpringApplicationBuilder(App.class, PriceList.class, CurrencyRunner.class).run().close();
        assertThat(output.getOut()).contains("currency: EUR");
    }
}
