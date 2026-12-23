package springlab.twopeopleeditthesamerow;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import springlab.transactions.Database;
import springlab.twopeopleeditthesamerow.versioned.SavesTheVersion;
import springlab.twopeopleeditthesamerow.versioned.ShopApp;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    private static final String CHANGE =
            "update product set price = 11, version = version + 1 where id = 1";

    @Test
    void theVersionAlsoCatchesAChangeMadeDuringTheRequest() {
        Database database = Database.empty();
        try (var app = start(database)) {
            var forms = app.getBean(SavesTheVersion.class);
            assertThatThrownBy(() -> transaction(app).executeWithoutResult(status -> {
                        forms.save(1, new ProductForm("Big mug", 10, 0L));
                        // Somebody else saves before this transaction writes its change.
                        database.sql().sql(CHANGE).update();
                    }))
                    .isInstanceOf(OptimisticLockingFailureException.class);

            assertThat(price(database)).isEqualTo(11);
        }
    }

    @Test
    void aFormWithoutAVersionIsTakenForANewProduct() {
        Database database = Database.empty();
        try (var app = start(database)) {
            var forms = app.getBean(SavesTheVersion.class);

            // Saved as a new row, which the primary key then refuses.
            assertThatThrownBy(() -> forms.save(1, new ProductForm("Big mug", 10, null)))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }
    }

    @Test
    void aRowLockEndsWithItsTransaction() {
        Database database = Database.empty();
        try (var app = start(database)) {
            var own = app.getBean(JdbcClient.class);
            JdbcClient other = database.sql();
            String impatient = "set lock_timeout = '100ms'; " + CHANGE;
            transaction(app).executeWithoutResult(status -> {
                own.sql("select price from product where id = 1 for update")
                        .query(Integer.class)
                        .single();
                assertThatThrownBy(() -> other.sql(impatient).update())
                        .hasMessageContaining("lock timeout");
            });

            other.sql(impatient).update();

            assertThat(price(database)).isEqualTo(11);
        }
    }

    private static int price(Database database) {
        return database.sql().sql("select price from product").query(Integer.class).single();
    }

    private static TransactionTemplate transaction(ConfigurableApplicationContext app) {
        return new TransactionTemplate(app.getBean(PlatformTransactionManager.class));
    }

    private static ConfigurableApplicationContext start(Database database) {
        return new SpringApplicationBuilder(ShopApp.class, SavesTheVersion.class)
                .web(WebApplicationType.NONE)
                .run(database.settings(TwoPeopleEditTheSameRowTest.V1));
    }
}
