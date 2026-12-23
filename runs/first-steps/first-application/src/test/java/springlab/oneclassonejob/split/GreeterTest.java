package springlab.oneclassonejob.split;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

/** "In depth": the words can be tried with plain Java, with nothing started. */
class GreeterTest {

    @Test
    void theGreeterWorksWithoutSpring() {
        assertThat(new Greeter().greet(List.of("Alan"))).isEqualTo("Hello, Alan!");
    }
}
