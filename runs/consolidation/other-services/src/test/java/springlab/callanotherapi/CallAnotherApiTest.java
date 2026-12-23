package springlab.callanotherapi;

import static org.assertj.core.api.Assertions.assertThat;
import static springlab.otherservices.Shop.get;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;
import org.springframework.web.servlet.HandlerExceptionResolver;
import org.springframework.web.servlet.ModelAndView;
import springlab.Recording;
import springlab.otherservices.Shop;

/** The shop asks a warehouse about a product it does not have, in three ways. */
class CallAnotherApiTest {

    /** What the warehouse and then the shop answered, and what the controller threw. */
    record Run(List<String> warehouseGot, int warehouse, int shop, String thrown) {}

    /** Notes the exception a request ends with, and leaves it to Spring as before. */
    static class Thrown implements HandlerExceptionResolver, Ordered {

        static final AtomicReference<Exception> LAST = new AtomicReference<>();

        @Override
        public ModelAndView resolveException(HttpServletRequest request,
                HttpServletResponse response, Object handler, Exception exception) {
            LAST.set(exception);
            return null;
        }

        @Override
        public int getOrder() {
            return HIGHEST_PRECEDENCE;
        }
    }

    static class NoteExceptions {
        @Bean
        Thrown thrown() {
            return new Thrown();
        }
    }

    private static final String FOUND = "{\"product\":1,\"left\":4}";

    @Test
    void recordsWhatTheShopAnswers() throws Exception {
        Run plain = run(AsItComes.class);
        Run declared = run(Declared.class);
        Run translated = run(Translated.class);

        var asked = List.of("GET /stock/9");
        assertThat(plain)
                .isEqualTo(new Run(asked, 404, 500, "HttpClientErrorException.NotFound"));
        assertThat(declared).isEqualTo(plain);
        assertThat(translated).isEqualTo(new Run(asked, 404, 404, "ResponseStatusException"));

        Map<String, Object> runs = new LinkedHashMap<>();
        runs.put("plain", plain);
        runs.put("declared", declared);
        runs.put("translated", translated);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("found", FOUND);
        recording.put("runs", runs);
        recording.put("stock", Recording.source(Stock.class));
        recording.put("plain", Recording.source(AsItComes.class));
        recording.put("client", Recording.source(WarehouseClient.class));
        recording.put("declared", Recording.source(Declared.class));
        recording.put("translated", Recording.source(Translated.class));
        recording.put("priceController", Recording.source(
                springlab.callanotherapi.buildit.PriceController.class));
        recording.put("bookController", Recording.source(
                springlab.callanotherapi.buildit.BookController.class));
        recording.put("properties", "prices.url=http://localhost:8081");
        Recording.save("call-another-api", recording);
    }

    private static Run run(Class<?> controller) {
        try (var warehouse = Warehouse.start();
                var app = Shop.start(List.of(ShopApp.class, controller, NoteExceptions.class),
                        Warehouse.at(warehouse))) {
            // A product the warehouse has comes through the same in all three.
            assertThat(get(app, "/products/1").body()).isEqualTo(FOUND);

            Thrown.LAST.set(null);
            List<String> before = new ArrayList<>(warehouse.requests());
            int shop = get(app, "/products/9").statusCode();
            List<String> asked = warehouse.requests().subList(before.size(),
                    warehouse.requests().size());
            var name = Thrown.LAST.get().getClass().getName();
            return new Run(List.copyOf(asked), askDirectly(warehouse), shop,
                    name.substring(name.lastIndexOf('.') + 1).replace('$', '.'));
        }
    }

    /** What the warehouse says about product 9 to whoever asks. */
    private static int askDirectly(springlab.otherservices.OtherSide warehouse) {
        return org.springframework.web.client.RestClient.create(warehouse.url()).get()
                .uri("/stock/9").exchange((request, response) -> response.getStatusCode().value());
    }
}
