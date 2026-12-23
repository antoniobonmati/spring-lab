package springlab;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.io.DefaultResourceLoader;

/** Starts an application whose src/main/resources is a folder the test wrote. */
public final class WithResources {

    private WithResources() {}

    public static ConfigurableApplicationContext start(Path resources, Class<?> application, String... arguments)
            throws IOException {
        var folder = new URLClassLoader(new URL[] {resources.toUri().toURL()}, application.getClassLoader());
        var all = new ArrayList<>(List.of("--server.address=127.0.0.1", "--server.port=0"));
        all.addAll(List.of(arguments));
        return new SpringApplicationBuilder(application)
                .resourceLoader(new DefaultResourceLoader(folder))
                .run(all.toArray(String[]::new));
    }
}
