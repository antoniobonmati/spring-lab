package springlab.onetomany;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.core.Ordered;
import org.springframework.core.PriorityOrdered;
import org.springframework.web.servlet.HandlerExceptionResolver;
import org.springframework.web.servlet.ModelAndView;
import springlab.Recording;
import springlab.relations.Database;
import springlab.relations.SqlLog;
import springlab.relations.SqlLog.Event;

/** Counts the lines of one order from four places, and records the SQL and the transaction. */
class OneToManyTest {

    /** What the line of code gave, "An exception" if it threw, and what happened on the way. */
    record Run(String result, String error, Integer status, List<Event> events) {}

    static final String V1 = "onetomany/v1";
    private static final String NO_OPEN_IN_VIEW = "--spring.jpa.open-in-view=false";

    @Test
    void recordsTheSameLineInFourPlaces() throws Exception {
        Run service = request(CountInService.class);
        Run controller = request(CountInController.class);
        Run noOpenInView = request(CountInController.class, NO_OPEN_IN_VIEW);
        Run startup = startup();

        assertThat(service.result()).isEqualTo("3");
        assertThat(kinds(service)).containsExactly("begin", "sql", "sql", "commit");
        assertThat(controller.result()).isEqualTo("3");
        // The second query runs after the transaction has ended.
        assertThat(kinds(controller)).containsExactly("begin", "sql", "commit", "sql");
        assertThat(noOpenInView.status()).isEqualTo(500);
        assertThat(kinds(noOpenInView)).containsExactly("begin", "sql", "commit", "error");
        assertThat(kinds(startup)).containsExactly("begin", "sql", "commit", "error");
        assertThat(noOpenInView.error())
                .isEqualTo(startup.error())
                .startsWith("LazyInitializationException")
                .contains("springlab.onetomany.Order.lines");
        assertThat(service.events().get(2).text()).contains("from order_line");

        Map<String, Object> runs = new LinkedHashMap<>();
        runs.put("service", service);
        runs.put("controller", controller);
        runs.put("noOpenInView", noOpenInView);
        runs.put("startup", startup);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("order", Recording.source(Order.class));
        recording.put("orderLine", Recording.source(OrderLine.class));
        recording.put("service", Recording.source(OrderService.class));
        recording.put("controller", Recording.source(CountInController.class));
        recording.put("startup", Recording.source(CountAtStartup.class));
        recording.put("noOpenInView", NO_OPEN_IN_VIEW.substring(2));
        recording.put("migration", Files.readString(
                        Path.of("src/main/resources/db/onetomany/buildit/V1__create_books.sql"))
                .strip());
        recording.put("bookPage", Recording.source(springlab.onetomany.buildit.BookPage.class));
        recording.put("book", Recording.source(springlab.onetomany.buildit.Book.class));
        recording.put("review", Recording.source(springlab.onetomany.buildit.Review.class));
        recording.put("bookService", Recording.source(springlab.onetomany.buildit.BookService.class));
        recording.put("bookController",
                Recording.source(springlab.onetomany.buildit.BookController.class));
        Recording.save("one-to-many", recording);
    }

    private static List<String> kinds(Run run) {
        return run.events().stream().map(Event::kind).toList();
    }

    private static Run request(Class<?> controller, String... settings) throws Exception {
        List<String> errors = new ArrayList<>();
        try (var app = new SpringApplicationBuilder(
                                OrderApp.class, OrderService.class, controller, SqlLog.class)
                        .initializers(context -> context.getBeanFactory()
                                .registerSingleton("seeErrors", new SeeErrors(errors)))
                        .run(Database.empty().settings(V1, settings));
                var http = HttpClient.newHttpClient()) {
            SqlLog.clear();
            var response = http.send(
                    HttpRequest.newBuilder(URI.create("http://127.0.0.1:"
                                    + app.getEnvironment().getProperty("local.server.port")
                                    + "/orders/1/line-count"))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            boolean failed = response.statusCode() != 200;
            return new Run(
                    failed ? "An exception" : response.body(),
                    failed ? errors.getFirst() : null,
                    response.statusCode(),
                    SqlLog.events());
        }
    }

    /** The task runs while the application starts, so a failure stops the start. */
    private static Run startup() {
        SqlLog.clear();
        String error = null;
        try {
            new SpringApplicationBuilder(
                            OrderApp.class, OrderService.class, CountAtStartup.class, SqlLog.class)
                    .run(Database.empty().settings(V1))
                    .close();
        } catch (Exception failure) {
            error = describe(failure);
            SqlLog.add("error", error);
        }
        assertThat(error).isNotNull();
        // Flyway and Hibernate start first; what matters begins with the task's transaction.
        List<Event> events = SqlLog.events();
        int begin = events.stream().map(Event::kind).toList().indexOf("begin");
        return new Run("An exception", error, null, events.subList(begin, events.size()));
    }

    private static String describe(Throwable failure) {
        Throwable cause = failure;
        while (cause.getCause() != null) cause = cause.getCause();
        return cause.getClass().getSimpleName() + ": " + cause.getMessage();
    }

    /** Sees each exception a request ends with, and leaves the answer to Spring. */
    private record SeeErrors(List<String> errors) implements HandlerExceptionResolver, PriorityOrdered {

        @Override
        public ModelAndView resolveException(
                HttpServletRequest request,
                HttpServletResponse response,
                Object handler,
                Exception failure) {
            errors.add(describe(failure));
            SqlLog.add("error", describe(failure));
            return null;
        }

        @Override
        public int getOrder() {
            return Ordered.HIGHEST_PRECEDENCE;
        }
    }
}
