package springlab.tryagaincarefully;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import springlab.Recording;
import springlab.otherservices.Shop;

/** The customer pays once while the bank's first two answers get lost. */
class TryAgainCarefullyTest {

    /** What the shop answered in the end, and every request the bank got on the way. */
    record Run(int shop, long charges, List<Bank.Attempt> attempts) {}

    @Test
    void recordsWhatTheBankTakes() throws Exception {
        Run noKey = run(NoKey.class);
        Run freshKey = run(FreshKey.class);
        Run orderKey = run(OrderKey.class);

        assertThat(noKey.shop()).isEqualTo(200);
        assertThat(noKey.charges()).isEqualTo(3);
        assertThat(noKey.attempts()).containsExactly(
                new Bank.Attempt(null, true, 503),
                new Bank.Attempt(null, true, 503),
                new Bank.Attempt(null, true, 200));
        assertThat(freshKey.charges()).isEqualTo(3);
        assertThat(freshKey.attempts()).extracting(Bank.Attempt::idempotencyKey)
                .containsExactly("random key 1", "random key 2", "random key 3");
        assertThat(orderKey.shop()).isEqualTo(200);
        assertThat(orderKey.charges()).isEqualTo(1);
        assertThat(orderKey.attempts()).containsExactly(
                new Bank.Attempt("order-7", true, 503),
                new Bank.Attempt("order-7", false, 503),
                new Bank.Attempt("order-7", false, 200));

        Map<String, Object> runs = new LinkedHashMap<>();
        runs.put("noKey", noKey);
        runs.put("freshKey", freshKey);
        runs.put("orderKey", orderKey);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("euros", 25);
        recording.put("runs", runs);
        recording.put("noKey", Recording.source(NoKey.class));
        recording.put("freshKey", Recording.source(FreshKey.class));
        recording.put("orderKey", Recording.source(OrderKey.class));
        recording.put("application", Recording.source(ShopApp.class));
        recording.put("buildApp",
                Recording.source(springlab.tryagaincarefully.buildit.BookApp.class));
        recording.put("supplier",
                Recording.source(springlab.tryagaincarefully.buildit.SupplierController.class));
        recording.put("bookOrders",
                Recording.source(springlab.tryagaincarefully.buildit.BookOrders.class));
        recording.put("supplierClient",
                Recording.source(springlab.tryagaincarefully.buildit.Supplier.class));
        recording.put("properties", "supplier.url=http://localhost:8080");
        Recording.save("try-again-carefully", recording);
    }

    private static Run run(Class<?> payments) {
        try (var bank = new Bank(2);
                var app = Shop.start(List.of(ShopApp.class, PayController.class, payments),
                        "bank.url=" + bank.url())) {
            int shop = Shop.post(app, "/orders/7/pay").statusCode();
            return new Run(shop, bank.charges(), labelled(bank.attempts));
        }
    }

    /** A random key is different every time: name each by the order it first appeared. */
    private static List<Bank.Attempt> labelled(List<Bank.Attempt> attempts) {
        List<String> random = new ArrayList<>();
        return attempts.stream().map(attempt -> {
            String sent = attempt.idempotencyKey();
            if (sent == null || sent.startsWith("order-")) {
                return attempt;
            }
            if (!random.contains(sent)) {
                random.add(sent);
            }
            return new Bank.Attempt("random key " + (random.indexOf(sent) + 1), attempt.charged(),
                    attempt.answer());
        }).toList();
    }
}
