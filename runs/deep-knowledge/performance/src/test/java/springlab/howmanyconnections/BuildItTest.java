package springlab.howmanyconnections;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @Test
    void theStockIsAnsweredWhileTheQuoteWaits() {
        var run = HowManyConnectionsTest.run(
                ReadThenAsk.class, "--spring.config.additional-location=classpath:one-connection.properties");
        assertThat(run.size()).isOne();
        assertThat(run.stockAnsweredFirst()).isTrue();
    }
}
