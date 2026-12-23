package springlab.whatrollsback;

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
import springlab.transactions.Database;
import springlab.transactions.SqlLog;
import springlab.transactions.SqlLog.Event;

/** Orders a product that is out of stock in three ways, and records what stays. */
class WhatRollsBackTest {

    /**
     * The answer, the exception with every class it inherits from, how the transaction ended and
     * the orders left in the table.
     */
    record Run(int status, List<String> thrown, List<Event> transaction, List<String> orders) {}

    static final String V1 = "whatrollsback/v1";
    private static final String PRODUCT = "Mug";

    @Test
    void recordsThreeWaysToFail() throws Exception {
        Run unchecked = run(ThrowsUnchecked.class);
        Run checked = run(ThrowsChecked.class);
        Run rollbackFor = run(RollsBackForChecked.class);

        assertThat(unchecked.status()).isEqualTo(500);
        assertThat(unchecked.thrown()).containsExactly(
                "IllegalStateException", "RuntimeException", "Exception", "Throwable");
        assertThat(unchecked.transaction().getLast().kind()).isEqualTo("rollback");
        assertThat(unchecked.orders()).isEmpty();
        // Same answer to the client, and the order was saved all the same.
        assertThat(checked.status()).isEqualTo(500);
        assertThat(checked.thrown())
                .containsExactly("OutOfStockException", "Exception", "Throwable");
        assertThat(checked.transaction().getLast().kind()).isEqualTo("commit");
        assertThat(checked.orders()).containsExactly(PRODUCT);
        assertThat(rollbackFor.status()).isEqualTo(500);
        assertThat(rollbackFor.thrown()).isEqualTo(checked.thrown());
        assertThat(rollbackFor.transaction().getLast().kind()).isEqualTo("rollback");
        assertThat(rollbackFor.orders()).isEmpty();

        Map<String, Object> runs = new LinkedHashMap<>();
        runs.put("unchecked", unchecked);
        runs.put("checked", checked);
        runs.put("rollbackFor", rollbackFor);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("product", PRODUCT);
        recording.put("runs", runs);
        recording.put("throwsUnchecked", Recording.source(ThrowsUnchecked.class));
        recording.put("throwsChecked", Recording.source(ThrowsChecked.class));
        recording.put("rollsBackForChecked", Recording.source(RollsBackForChecked.class));
        recording.put("exception", Recording.source(OutOfStockException.class));
        recording.put("migration", Files.readString(Path.of(
                        "src/main/resources/db/whatrollsback/buildit/V1__create_orders.sql"))
                .strip());
        recording.put("stockException",
                Recording.source(springlab.whatrollsback.buildit.OutOfStockException.class));
        recording.put("orderService",
                Recording.source(springlab.whatrollsback.buildit.OrderService.class));
        recording.put("orderController",
                Recording.source(springlab.whatrollsback.buildit.OrderController.class));
        Recording.save("what-rolls-back", recording);
    }

    private static Run run(Class<? extends Shop> shop) throws Exception {
        Database database = Database.empty();
        List<String> thrown = new ArrayList<>();
        try (var app = new SpringApplicationBuilder(
                                ShopApp.class, OrderController.class, shop, SqlLog.class)
                        .initializers(context -> context.getBeanFactory()
                                .registerSingleton("seeErrors", new SeeErrors(thrown)))
                        .run(database.settings(V1));
                var http = HttpClient.newHttpClient()) {
            SqlLog.clear();
            var response = http.send(
                    HttpRequest.newBuilder(URI.create("http://127.0.0.1:"
                                    + app.getEnvironment().getProperty("local.server.port")
                                    + "/orders?product=" + PRODUCT))
                            .POST(HttpRequest.BodyPublishers.noBody())
                            .build(),
                    HttpResponse.BodyHandlers.discarding());
            return new Run(response.statusCode(), thrown, SqlLog.events(), orders(database));
        }
    }

    static List<String> orders(Database database) {
        return database.sql()
                .sql("select product from orders order by id")
                .query(String.class)
                .list();
    }

    /** Notes the family of each exception a request ends with, and leaves the answer to Spring. */
    private record SeeErrors(List<String> thrown) implements HandlerExceptionResolver, PriorityOrdered {

        @Override
        public ModelAndView resolveException(
                HttpServletRequest request,
                HttpServletResponse response,
                Object handler,
                Exception failure) {
            for (Class<?> type = failure.getClass();
                    type != Object.class;
                    type = type.getSuperclass()) {
                thrown.add(type.getSimpleName());
            }
            return null;
        }

        @Override
        public int getOrder() {
            return Ordered.HIGHEST_PRECEDENCE;
        }
    }
}
