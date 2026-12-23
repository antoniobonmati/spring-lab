package springlab.saveandsendtogether;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import springlab.saveandsendtogether.buildit.App;
import springlab.saveandsendtogether.buildit.Relay;
import springlab.saveandsendtogether.buildit.Shop;
import springlab.testing.Jvm;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    static String resource(String name) {
        try {
            return Files.readString(Path.of("src/main/resources", name), StandardCharsets.UTF_8).strip();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Test
    void theOrderPlacedJustBeforeTheCrashIsSentAfterTheRestart(@TempDir Path directory) {
        String[] arguments = {
            App.class.getName() + "," + Shop.class.getName() + "," + Relay.class.getName(),
            "--spring.config.additional-location=classpath:shop.properties",
            "--spring.sql.init.schema-locations=classpath:shop-schema.sql",
            "--spring.datasource.url=jdbc:h2:file:" + directory.resolve("shop") + ";WRITE_DELAY=0"
        };
        String[] withOrder = Arrays.copyOf(arguments, arguments.length + 1);
        withOrder[arguments.length] = "--order";

        try (var first = Jvm.start(ShopProcess.class, withOrder)) {
            assertThat(first.waitForExit()).as(first.output()).isOne();
            assertThat(first.output()).doesNotContain("sent: coffee");
        }
        try (var second = Jvm.start(ShopProcess.class, arguments)) {
            SaveAndSendTogetherTest.await(() -> !second.isAlive() || second.output().contains("sent: coffee"));
            assertThat(second.output()).contains("sent: coffee");
        }
    }
}
