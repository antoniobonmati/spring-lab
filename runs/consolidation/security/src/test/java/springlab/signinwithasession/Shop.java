package springlab.signinwithasession;

import jakarta.servlet.http.HttpSessionEvent;
import jakarta.servlet.http.HttpSessionListener;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;

/** How the tests of this lesson start an application with one user, made up for each test. */
final class Shop {

    static final String PASSWORD = UUID.randomUUID().toString();

    /** Counts the sessions the application holds. It takes no part in the answers. */
    static class Sessions implements HttpSessionListener {

        final AtomicInteger held = new AtomicInteger();
        volatile int idleSeconds;

        @Override
        public void sessionCreated(HttpSessionEvent event) {
            held.incrementAndGet();
            idleSeconds = event.getSession().getMaxInactiveInterval();
        }

        @Override
        public void sessionDestroyed(HttpSessionEvent event) {
            held.decrementAndGet();
        }
    }

    static class Watch {
        @Bean
        Sessions sessions() {
            return new Sessions();
        }
    }

    static ConfigurableApplicationContext start(Class<?> application, String... more) {
        List<String> settings = new ArrayList<>(List.of(
                "--server.address=127.0.0.1",
                "--server.port=0",
                "--spring.security.user.name=ana",
                "--spring.security.user.password=" + PASSWORD));
        settings.addAll(List.of(more));
        return new SpringApplicationBuilder(application, Watch.class)
                .run(settings.toArray(String[]::new));
    }

    /** Where a redirect goes, without the address of the server or a session id in it. */
    static String to(HttpResponse<?> response) {
        return response.headers()
                .firstValue("Location")
                .map(to -> to.replaceFirst("^https?://[^/]+", "").replaceFirst(";jsessionid=\\w+", ""))
                .orElse(null);
    }
}
