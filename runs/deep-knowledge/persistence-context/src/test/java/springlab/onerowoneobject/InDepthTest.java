package springlab.onerowoneobject;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.EntityManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import springlab.testing.Database;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    record Inside(EntityManager entities, ProductRepository products, JdbcClient jdbc, Database database) {}

    /** Loads the product and lets somebody else make it 12, all in one transaction. */
    private static Database afterTheOtherCommitted(Consumer<Inside> work) {
        Database database = Database.empty();
        try (var app = OneRowOneObjectTest.start(database)) {
            app.getBean(TransactionTemplate.class).executeWithoutResult(status -> {
                var inside = new Inside(
                        app.getBean(EntityManager.class),
                        app.getBean(ProductRepository.class),
                        app.getBean(JdbcClient.class),
                        database);
                inside.products().findById(1L).orElseThrow();
                OneRowOneObjectTest.raiseTo12(database).run();
                work.accept(inside);
            });
        }
        return database;
    }

    private static Product load(Inside inside) {
        return inside.products().findById(1L).orElseThrow();
    }

    @Test
    void theSameTransactionReads12WithItsOwnSql() {
        afterTheOtherCommitted(inside -> {
            int row = inside.jdbc().sql("select price from product where id = 1").query(Integer.class).single();
            assertThat(row).isEqualTo(12);
            assertThat(load(inside).getPrice()).isEqualTo(10);
        });
    }

    @Test
    void aNewRowIsStillFoundNextToTheOldObject() {
        afterTheOtherCommitted(inside -> {
            inside.database().sql().sql("insert into product (id, name, price) values (2, 'Cup', 12)").update();
            assertThat(inside.products().findByPrice(12)).extracting(Product::getPrice).containsExactlyInAnyOrder(10, 12);
        });
    }

    @Test
    void afterClearTheRowIsReadAgainIntoANewObject() {
        afterTheOtherCommitted(inside -> {
            Product old = load(inside);
            inside.entities().clear();
            assertThat(load(inside)).isNotSameAs(old).extracting(Product::getPrice).isEqualTo(12);
        });
    }

    @Test
    void renamingTheStaleObjectPutsTheOldPriceBack() {
        Database database = afterTheOtherCommitted(inside -> load(inside).setName("Big mug"));
        assertThat(OneRowOneObjectTest.stored(database)).isEqualTo(10);
    }

    @RestController
    static class TwoTransactions {
        private final ProductRepository products;
        private final Database database;

        TwoTransactions(ProductRepository products, Database database) {
            this.products = products;
            this.database = database;
        }

        @GetMapping("/twice")
        String twice() {
            int first = products.findById(1L).orElseThrow().getPrice();
            OneRowOneObjectTest.raiseTo12(database).run();
            return first + " " + products.findById(1L).orElseThrow().getPrice();
        }
    }

    @Test
    void withOpenInViewASecondTransactionOfTheRequestGetsTheOldObject() throws Exception {
        assertThat(twoTransactionsOfOneRequest(true)).isEqualTo("10 10");
        assertThat(twoTransactionsOfOneRequest(false)).isEqualTo("10 12");
    }

    private static String twoTransactionsOfOneRequest(boolean openInView) throws Exception {
        Database database = Database.empty();
        try (var app = new SpringApplicationBuilder(App.class, TwoTransactions.class)
                        .initializers(context -> context.getBeanFactory().registerSingleton("database", database))
                        .run(database.settings(
                                "--spring.jpa.hibernate.ddl-auto=create", "--spring.jpa.open-in-view=" + openInView));
                var http = HttpClient.newHttpClient()) {
            database.sql().sql("insert into product (id, name, price) values (1, 'Mug', 10)").update();
            var uri = URI.create(
                    "http://127.0.0.1:" + app.getEnvironment().getProperty("local.server.port") + "/twice");
            return http.send(HttpRequest.newBuilder(uri).build(), HttpResponse.BodyHandlers.ofString()).body();
        }
    }
}
