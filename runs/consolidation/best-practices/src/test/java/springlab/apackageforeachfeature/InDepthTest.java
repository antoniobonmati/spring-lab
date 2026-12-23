package springlab.apackageforeachfeature;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import springlab.bestpractices.Javac;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    @Test
    void springServesAControllerThatIsNotPublic() throws Exception {
        assertThat(Shop.get(springlab.apackageforeachfeature.closed.ShopApp.class,
                "/orders/total")).isEqualTo("60");
    }

    @Test
    void aPackageInsideAPackageIsAnotherPackage(@TempDir Path folder) throws Exception {
        Path source = Files.writeString(folder.resolve("Peek.java"), """
                package springlab.apackageforeachfeature.closed.orders.internal;

                import springlab.apackageforeachfeature.closed.orders.OrderRepository;

                class Peek {
                    OrderRepository orders;
                }
                """);

        assertThat(Javac.compile(source, folder))
                .anyMatch(complaint -> complaint.contains("is not public"));
    }
}
