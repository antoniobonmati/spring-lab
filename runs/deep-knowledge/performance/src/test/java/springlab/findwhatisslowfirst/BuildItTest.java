package springlab.findwhatisslowfirst;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @Test
    void theListIsStillAnsweredWithOpenInViewOff() {
        try (var app = FindWhatIsSlowFirstTest.start(LineOrders.class, "--spring.jpa.open-in-view=false")) {
            assertThat(FindWhatIsSlowFirstTest.get(app, "/orders").statusCode()).isEqualTo(200);
        }
    }
}
