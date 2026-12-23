package springlab.loadedtoolate;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Field;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;
import org.hibernate.Hibernate;
import org.hibernate.LazyInitializationException;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import springlab.Recording;
import springlab.loadedtoolate.shop.AfterTheTransaction;
import springlab.loadedtoolate.shop.App;
import springlab.loadedtoolate.shop.Customer;
import springlab.loadedtoolate.shop.CustomerRepository;
import springlab.loadedtoolate.shop.InTheTransaction;
import springlab.testing.Database;
import springlab.testing.SqlLog;

/** Compares the customer of an order with the signed-in one, four ways, and records what happens. */
class LoadedTooLateTest {

    /** "true", "false" or the exception, and what was sent while the comparison ran. */
    record Run(String result, List<String> statements) {}

    /** The object that order.getCustomer() gave, before anything was called on it. */
    record StandIn(String className, boolean loaded, String emailField) {}

    @Test
    void recordsFourComparisons() throws Exception {
        Map<String, Map<String, Run>> runs = new LinkedHashMap<>();
        runs.put("signedIn", both(
                (app, ana) -> app.getBean(InTheTransaction.class).signedInEquals(1, ana),
                (app, ana) -> app.getBean(AfterTheTransaction.class).signedInEquals(1, ana)));
        runs.put("owner", both(
                (app, ana) -> app.getBean(InTheTransaction.class).ownerEquals(1, ana),
                (app, ana) -> app.getBean(AfterTheTransaction.class).ownerEquals(1, ana)));

        // It is her order each time.
        assertThat(runs.get("signedIn").get("inside").result()).isEqualTo("false");
        assertThat(runs.get("signedIn").get("after").result()).isEqualTo("false");
        assertThat(runs.get("owner").get("inside").result()).isEqualTo("true");
        assertThat(runs.get("owner").get("after").result()).isEqualTo("LazyInitializationException");
        // The customer is read only when a method is called on the stand-in while it can still load.
        runs.forEach((call, byPlace) -> byPlace.forEach((place, run) -> {
            assertThat(run.statements()).first().asString().contains("from purchase_order");
            assertThat(run.statements()).hasSize(call.equals("owner") && place.equals("inside") ? 2 : 1);
        }));

        StandIn standIn = standIn();
        assertThat(standIn).isEqualTo(new StandIn("Customer$HibernateProxy", false, null));

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("standIn", standIn);
        recording.put("email", "ana@example.com");
        recording.put("customer", Recording.source(Customer.class));
        recording.put("order", Recording.source(springlab.loadedtoolate.shop.PurchaseOrder.class));
        recording.put("inside", Recording.source(InTheTransaction.class));
        recording.put("after", Recording.source(AfterTheTransaction.class));
        recording.put("fixedCustomer", Recording.source(springlab.loadedtoolate.buildit.Customer.class));
        recording.put("fixedOrder", Recording.source(springlab.loadedtoolate.buildit.PurchaseOrder.class));
        recording.put("check", Recording.source(springlab.loadedtoolate.buildit.OwnerCheck.class));
        recording.put("runner", Recording.source(springlab.loadedtoolate.buildit.OwnerRunner.class));
        Recording.save("loaded-too-late", recording);
    }

    static ConfigurableApplicationContext start(Database database, Class<?>... classes) {
        var app = new SpringApplicationBuilder(App.class, SqlLog.class)
                .sources(classes)
                .web(WebApplicationType.NONE)
                .run(database.settings("--spring.jpa.hibernate.ddl-auto=create"));
        database.sql().sql("insert into customer (id, email) values (1, 'ana@example.com')").update();
        database.sql().sql("insert into purchase_order (id, customer_id) values (1, 1)").update();
        return app;
    }

    static ConfigurableApplicationContext shop(Database database) {
        return start(database, InTheTransaction.class, AfterTheTransaction.class);
    }

    private interface Comparison extends BiPredicate<ConfigurableApplicationContext, Customer> {}

    private static Map<String, Run> both(Comparison inside, Comparison after) {
        Map<String, Run> runs = new LinkedHashMap<>();
        runs.put("inside", run(inside));
        runs.put("after", run(after));
        return runs;
    }

    private static Run run(Comparison comparison) {
        try (var app = shop(Database.empty())) {
            // Loaded earlier, by a transaction of its own: what a sign-in would keep.
            Customer ana = app.getBean(CustomerRepository.class).findById(1L).orElseThrow();
            SqlLog.clear();
            String result;
            try {
                result = String.valueOf(comparison.test(app, ana));
            } catch (LazyInitializationException failure) {
                result = failure.getClass().getSimpleName();
            }
            return new Run(result, SqlLog.statements());
        }
    }

    private static StandIn standIn() throws Exception {
        try (var app = shop(Database.empty())) {
            Customer owner = app.getBean(InTheTransaction.class).ownerOf(1);
            Field email = Customer.class.getDeclaredField("email");
            email.setAccessible(true);
            // Hibernate numbers or hashes nothing into the name today; keep it that way if it starts.
            String name = owner.getClass().getSimpleName().replaceAll("(HibernateProxy)\\$.*$", "$1");
            return new StandIn(name, Hibernate.isInitialized(owner), (String) email.get(owner));
        }
    }
}
