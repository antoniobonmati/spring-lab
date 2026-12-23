package springlab.startfaster;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    @SpringBootConfiguration
    @EnableAutoConfiguration(
            excludeName = "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration")
    @EnableScheduling
    static class Scheduling {}

    static class Cleaner {
        @Scheduled(fixedDelay = 3_600_000)
        void clean() {}
    }

    static class Quiet {}

    @Test
    void aBeanWithAScheduledMethodIsStillMadeAtStartup() {
        try (var app = new SpringApplicationBuilder(Scheduling.class)
                .sources(Cleaner.class, Quiet.class)
                .web(WebApplicationType.NONE)
                .run("--spring.main.lazy-initialization=true")) {
            var beans = app.getBeanFactory();
            assertThat(beans.containsSingleton(app.getBeanNamesForType(Cleaner.class)[0])).isTrue();
            assertThat(beans.containsSingleton(app.getBeanNamesForType(Quiet.class)[0])).isFalse();
        }
    }

    @Test
    void afterAJarChangesTheCacheIsNotUsedAndTheShopStillStarts(@TempDir Path directory) throws IOException {
        var shop = new Shop(directory);
        Path cache = directory.resolve("app.aot");
        shop.train(cache, "--mail.host=localhost");
        List<String> useIt = List.of("-XX:AOTCache=" + cache);
        assertThat(shop.start(useIt, "--mail.host=localhost").fromCache()).isTrue();

        try (var jar = FileSystems.newFileSystem(shop.app)) {
            Files.writeString(jar.getPath("added.txt"), "a new version");
        }
        var after = shop.start(useIt, "--mail.host=localhost");

        assertThat(after.exitCode()).as(after.output()).isZero();
        assertThat(after.fromCache()).isFalse();
    }
}
