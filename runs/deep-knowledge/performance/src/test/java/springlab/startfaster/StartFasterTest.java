package springlab.startfaster;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.SpringBootVersion;
import springlab.Recording;

/** Starts the same shop four ways, and each time also with a setting missing and one added. */
class StartFasterTest {

    private static final String HOST = "--mail.host=localhost";

    /**
     * One way to start: the options of the JVM and of the application, the shop's beans when it had
     * started and after one request, all the beans at start, whether configuration classes were
     * read, whether Spring's classes came from an AOT cache, what GET /reports answers when
     * app.reports=true is given at start, and whether it starts without mail.host.
     */
    record Way(
            List<String> options,
            List<String> atStart,
            List<String> afterRequest,
            int allAtStart,
            boolean readsConfigurationClasses,
            boolean fromCache,
            int reportsPage,
            boolean startsWithoutMailHost,
            int ordersWithoutMailHost) {}

    @Test
    void recordsFourWaysToStart(@TempDir Path directory) throws IOException {
        var shop = new Shop(directory);
        Path cache = directory.resolve("app.aot");
        shop.train(cache, HOST);

        Map<String, Way> ways = new LinkedHashMap<>();
        ways.put("plain", way(shop, List.of(), List.of()));
        ways.put("lazy", way(shop, List.of(), List.of("--spring.main.lazy-initialization=true")));
        ways.put("aot", way(shop, List.of("-Dspring.aot.enabled=true"), List.of()));
        ways.put("cache", way(shop, List.of("-XX:AOTCache=" + cache), List.of()));

        var shopBeans = List.of("orderController", "orders", "mail");
        assertThat(ways.get("plain").atStart()).isEqualTo(shopBeans);
        assertThat(ways.get("lazy").atStart()).isEmpty();
        assertThat(ways.get("aot").atStart()).isEqualTo(shopBeans);
        assertThat(ways.get("cache").atStart()).isEqualTo(shopBeans);
        ways.values().forEach(way -> assertThat(way.afterRequest()).isEqualTo(shopBeans));
        assertThat(ways.get("lazy").allAtStart()).isLessThan(ways.get("plain").allAtStart());

        assertThat(ways.get("aot").readsConfigurationClasses()).isFalse();
        assertThat(ways.get("plain").readsConfigurationClasses()).isTrue();
        assertThat(ways.get("cache").fromCache()).isTrue();
        assertThat(ways.get("plain").fromCache()).isFalse();

        // What each costs.
        assertThat(ways.get("aot").reportsPage()).isEqualTo(404);
        assertThat(ways.get("plain").reportsPage()).isEqualTo(200);
        assertThat(ways.get("lazy").reportsPage()).isEqualTo(200);
        assertThat(ways.get("cache").reportsPage()).isEqualTo(200);
        assertThat(ways.get("lazy").startsWithoutMailHost()).isTrue();
        assertThat(ways.get("lazy").ordersWithoutMailHost()).isEqualTo(500);
        assertThat(List.of("plain", "aot", "cache"))
                .allSatisfy(name -> assertThat(ways.get(name).startsWithoutMailHost()).isFalse());

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("ways", ways);
        recording.put("training", Shop.training("app.aot"));
        recording.put("mail", Recording.source(Mail.class));
        recording.put("reports", Recording.source(Reports.class));
        recording.put("app", Recording.source(App.class));
        recording.put("plugin", processAot(Files.readString(Path.of("pom.xml"))));
        recording.put("buildApp", Recording.source(springlab.startfasterbuildit.App.class));
        recording.put("buildMail", Recording.source(springlab.startfasterbuildit.Mail.class));
        recording.put("buildProperties",
                Files.readString(Path.of("src/main/resources/lazy.properties")).strip());
        Recording.save("start-faster", recording);
    }

    /** The plugin as this module's pom.xml has it. */
    private static String processAot(String pom) {
        int from = pom.indexOf("<plugin>", pom.indexOf("<plugins>"));
        int to = pom.indexOf("</plugin>", from) + "</plugin>".length();
        return pom.substring(pom.lastIndexOf('\n', from) + 1, to).stripIndent().replace("\t", "  ");
    }

    private static Way way(Shop shop, List<String> jvm, List<String> application) {
        var plain = shop.start(jvm, with(application, HOST));
        var reports = shop.start(jvm, with(application, HOST, "--app.reports=true"));
        var noHost = shop.start(jvm, with(application));
        assertThat(plain.exitCode()).as(plain.output()).isZero();
        assertThat(reports.exitCode()).as(reports.output()).isZero();
        if (noHost.exitCode() != 0) {
            assertThat(noHost.output()).contains("mail.host");
        }

        var options = new java.util.ArrayList<>(jvm.stream()
                // The path of the cache is this run's own.
                .map(option -> option.startsWith("-XX:AOTCache=") ? "-XX:AOTCache=app.aot" : option)
                .toList());
        options.addAll(application);
        return new Way(
                options,
                names(plain.probe().get("atStart")),
                names(plain.probe().get("afterRequest")),
                Integer.parseInt(plain.probe().get("allAtStart")),
                Boolean.parseBoolean(plain.probe().get("readsConfigurationClasses")),
                plain.fromCache(),
                Integer.parseInt(reports.probe().get("reportsPage")),
                noHost.exitCode() == 0,
                noHost.exitCode() == 0 ? Integer.parseInt(noHost.probe().get("orders")) : 0);
    }

    private static List<String> names(String beans) {
        return beans.isEmpty() ? List.of() : List.of(beans.split(","));
    }

    private static String[] with(List<String> application, String... more) {
        var all = new java.util.ArrayList<>(application);
        all.addAll(List.of(more));
        return all.toArray(String[]::new);
    }
}
