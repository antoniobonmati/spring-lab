package springlab.whichsettingwins;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @Test
    void theLogShowsTheFileOutsideAndTheArgumentWinsOverIt() throws Exception {
        var setup = WhichSettingWinsTest.setup();
        setup.inJar.remove("application.properties");
        assertThat(Launch.start(setup).logged()).isEqualTo(WhichSettingWinsTest.OUTSIDE);
        setup.arguments.add("--greeting=Hello");
        assertThat(Launch.start(setup).logged()).isEqualTo("Hello");
    }
}
