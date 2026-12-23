package springlab.writeyourownaspect;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @Test
    void oneAspectCatchesTheMarkedMethodAndTheMarkedClass() {
        var marked = WriteYourOwnAspectTest.run(
                LoggedAspect.class,
                springlab.writeyourownaspect.onmethod.OrderService.class,
                springlab.writeyourownaspect.onmethod.OrderService.class,
                service -> {
                    service.place();
                    service.cancel();
                });
        assertThat(marked.logged()).containsExactly("logged place()");

        var wholly = WriteYourOwnAspectTest.run(
                LoggedAspect.class,
                springlab.writeyourownaspect.onclass.OrderService.class,
                springlab.writeyourownaspect.onclass.OrderService.class,
                service -> {
                    service.place();
                    service.cancel();
                });
        assertThat(wholly.logged()).containsExactly("logged place()", "logged cancel()");
    }
}
