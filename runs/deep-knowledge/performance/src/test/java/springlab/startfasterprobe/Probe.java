package springlab.startfasterprobe;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import springlab.startfaster.App;

/**
 * Starts the shop in this JVM and prints what it finds: which of the shop's beans exist when it has
 * started and after its first request, and what its pages answer. It is outside the shop's package,
 * so that the shop does not scan it.
 */
public final class Probe {

    private static final List<String> SHOP = List.of("orderController", "orders", "mail", "reports");

    public static void main(String[] args) throws IOException, InterruptedException {
        var app = new SpringApplication(App.class);
        // Where Spring AOT looks for what it generated.
        app.setMainApplicationClass(App.class);
        try (ConfigurableApplicationContext context = app.run(args)) {
            var beans = context.getBeanFactory();
            say("atStart", built(beans));
            say("allAtStart", beans.getSingletonCount());
            say("readsConfigurationClasses", context.containsBeanDefinition(
                    "org.springframework.context.annotation.internalConfigurationAnnotationProcessor"));
            var port = context.getEnvironment().getProperty("local.server.port");
            say("orders", get(port, "/orders"));
            say("afterRequest", built(beans));
            say("reportsPage", get(port, "/reports"));
        }
    }

    private static String built(ConfigurableListableBeanFactory beans) {
        return String.join(",", SHOP.stream().filter(beans::containsSingleton).toList());
    }

    private static int get(String port, String path) throws IOException, InterruptedException {
        try (var client = HttpClient.newHttpClient()) {
            var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path)).build();
            return client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
        }
    }

    private static void say(String name, Object value) {
        System.out.println("probe " + name + "=" + value);
    }
}
