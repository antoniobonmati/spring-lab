package springlab.savedwithoutsave;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.EntityManager;
import java.util.function.Consumer;
import org.hibernate.Session;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import springlab.testing.Database;
import springlab.testing.SqlLog;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    /** What a test may use inside one transaction. */
    record Inside(EntityManager entities, ProductRepository products, JdbcClient jdbc, Database database) {}

    /** Runs in one transaction of a fresh application, and gives the price left in the table. */
    private static int inTransaction(boolean readOnly, Consumer<Inside> work) {
        Database database = Database.empty();
        try (var app = new SpringApplicationBuilder(App.class, SqlLog.class)
                .web(WebApplicationType.NONE)
                .run(database.settings("--spring.jpa.hibernate.ddl-auto=create"))) {
            database.sql().sql("insert into product (id, name, price) values (1, 'Mug', 10)").update();
            var transaction = app.getBean(TransactionTemplate.class);
            transaction.setReadOnly(readOnly);
            SqlLog.clear();
            transaction.executeWithoutResult(status -> work.accept(new Inside(
                    app.getBean(EntityManager.class),
                    app.getBean(ProductRepository.class),
                    app.getBean(JdbcClient.class),
                    database)));
            return SavedWithoutSaveTest.stored(database);
        }
    }

    private static Product load(Inside inside) {
        return inside.products().findById(1L).orElseThrow();
    }

    private static int count(String start) {
        return (int) SqlLog.statements().stream().filter(sql -> sql.startsWith(start)).count();
    }

    @Test
    void saveOnAManagedEntityGivesItBackAndSendsNothingMore() {
        int stored = inTransaction(false, inside -> {
            Product product = load(inside);
            product.setPrice(8);
            assertThat(inside.products().save(product)).isSameAs(product);
            assertThat(SqlLog.statements()).hasSize(1);
        });
        assertThat(stored).isEqualTo(8);
        assertThat(count("update")).isOne();
    }

    @Test
    void aQueryOnTheSameTableSendsTheUpdateEarlyButDoesNotCommitIt() {
        inTransaction(false, inside -> {
            load(inside).setPrice(8);
            assertThat(inside.entities()
                            .createQuery("select count(p) from Product p where p.price = 8", Long.class)
                            .getSingleResult())
                    .isOne();
            assertThat(SqlLog.statements()).extracting(sql -> sql.split(" ")[0])
                    .containsExactly("select", "update", "select");
            // Sent, and still nobody else can see it.
            assertThat(SavedWithoutSaveTest.stored(inside.database())).isEqualTo(10);
        });
    }

    @Test
    void jdbcSqlInTheSameTransactionDoesNotSeeTheChange() {
        inTransaction(false, inside -> {
            load(inside).setPrice(8);
            int price = inside.jdbc().sql("select price from product where id = 1").query(Integer.class).single();
            assertThat(price).isEqualTo(10);
            assertThat(count("update")).isZero();
        });
    }

    @Test
    void aDetachedEntityIsNotWatched() {
        int stored = inTransaction(false, inside -> {
            Product product = load(inside);
            inside.entities().detach(product);
            product.setPrice(8);
        });
        assertThat(stored).isEqualTo(10);
    }

    @Test
    void aReadOnlyTransactionWithItsOwnContextLoadsReadOnlyEntities() {
        int stored = inTransaction(true, inside -> {
            Product product = load(inside);
            assertThat(inside.entities().unwrap(Session.class).isReadOnly(product)).isTrue();
            product.setPrice(8);
            inside.entities().flush();
        });
        assertThat(stored).isEqualTo(10);
        assertThat(count("update")).isZero();
    }

    @Test
    void theCommitOfAJdbcOnlyMethodFlushesTheRequestsContextToo() throws Exception {
        Database database = Database.empty();
        try (var app = new SpringApplicationBuilder(
                        App.class, SaleController.class, PlainDiscount.class, JdbcVisits.class)
                .run(database.settings("--spring.jpa.hibernate.ddl-auto=create"))) {
            database.sql().sql("insert into product (id, name, price) values (1, 'Mug', 10)").update();
            SavedWithoutSaveTest.get(app, "/products/1/sale-price");
            assertThat(SavedWithoutSaveTest.stored(database)).isEqualTo(8);
        }
    }

    /** The same counter written with plain SQL. */
    static class JdbcVisits extends Visits {
        private final JdbcClient jdbc;

        JdbcVisits(VisitRepository visits, JdbcClient jdbc) {
            super(visits);
            this.jdbc = jdbc;
        }

        @Override
        @Transactional
        public void count(String page) {
            jdbc.sql("insert into visit (page) values (?)").param(page).update();
        }
    }
}
