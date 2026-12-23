package springlab.whatiswrappedaroundyourbean;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

/** Proves that the "Now build it" solution does what "You are done when" says. */
@ExtendWith(OutputCaptureExtension.class)
class BuildItTest {

    @Test
    void withTheCacheOutsideTwoCallsBeginOneTransaction(CapturedOutput output) {
        new SpringApplicationBuilder(App.class, PriceService.class, CacheOutside.class, PriceRunner.class)
                .run("--logging.level.org.springframework.jdbc.support.JdbcTransactionManager=debug")
                .close();
        assertThat(output.getOut()).contains("PriceService$$SpringCGLIB", "CacheInterceptor", "TransactionInterceptor");
        assertThat(output.getOut()).containsOnlyOnce("Creating new transaction");
    }
}
