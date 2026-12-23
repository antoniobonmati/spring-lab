package springlab.threadsthatcostlittle;

import com.zaxxer.hikari.HikariDataSource;
import jakarta.servlet.Filter;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.apache.tomcat.util.threads.ThreadPoolExecutor;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.tomcat.TomcatWebServer;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import springlab.testing.Database;

/** The application, running, and what a test may ask it about the requests it has. */
final class Running implements AutoCloseable {

    private final ConfigurableApplicationContext app;
    private final AtomicInteger entered = new AtomicInteger();
    private final AtomicReference<Thread> thread = new AtomicReference<>();

    private Running(Database database, String serviceUrl, String[] more) {
        Filter counting = (request, response, chain) -> {
            entered.incrementAndGet();
            thread.set(Thread.currentThread());
            chain.doFilter(request, response);
        };
        var settings = new ArrayList<>(List.of(
                "--spring.sql.init.mode=always",
                "--spring.sql.init.schema-locations=classpath:orders-schema.sql",
                "--prices.url=" + serviceUrl));
        settings.addAll(List.of(more));
        app = new SpringApplicationBuilder(App.class)
                .sources(Shop.class)
                .initializers(context -> context.getBeanFactory().registerSingleton("counting", counting))
                .run(database.settings(settings.toArray(String[]::new)));
    }

    static Running start(Database database, String serviceUrl, String... more) {
        return new Running(database, serviceUrl, more);
    }

    URI uri(String path) {
        return URI.create("http://127.0.0.1:" + property("local.server.port") + path);
    }

    String property(String name) {
        return app.getEnvironment().getProperty(name);
    }

    <T> T bean(Class<T> type) {
        return app.getBean(type);
    }

    /** Requests that have a thread and are inside the application. */
    int entered() {
        return entered.get();
    }

    Thread thread() {
        return thread.get();
    }

    /** Requests Tomcat has read and has no thread for. Virtual threads have no queue. */
    int waitingForThread() {
        var server = (TomcatWebServer) ((WebServerApplicationContext) app).getWebServer();
        var executor = server.getTomcat().getConnector().getProtocolHandler().getExecutor();
        return executor instanceof ThreadPoolExecutor pool ? pool.getQueue().size() : 0;
    }

    int waitingForConnection() {
        return app.getBean(HikariDataSource.class).getHikariPoolMXBean().getThreadsAwaitingConnection();
    }

    @Override
    public void close() {
        app.close();
    }
}
