package springlab.namesforresources;

import java.net.URI;
import java.util.Arrays;
import java.util.stream.Collectors;
import org.springframework.context.ConfigurableApplicationContext;

/** How the tests of this lesson start an application and find it. */
final class Shop {

    static final String[] SETTINGS = {
        "--server.address=127.0.0.1",
        "--server.port=0",
        // Another lesson of this topic uses a database; this one has none.
        "--spring.autoconfigure.exclude="
                + "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration"
    };

    /** Spring lists the methods of an Allow header in no fixed order. */
    static String sorted(String allow) {
        return Arrays.stream(allow.split(", *")).sorted().collect(Collectors.joining(", "));
    }

    static URI address(ConfigurableApplicationContext app, String path) {
        return URI.create("http://127.0.0.1:"
                + app.getEnvironment().getProperty("local.server.port") + path);
    }
}
