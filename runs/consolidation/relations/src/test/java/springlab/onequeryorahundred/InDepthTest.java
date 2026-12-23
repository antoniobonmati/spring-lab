package springlab.onequeryorahundred;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import springlab.onequeryorahundred.eager.EagerApp;
import springlab.onequeryorahundred.lazy.FindAll;
import springlab.onequeryorahundred.lazy.LazyApp;
import springlab.onequeryorahundred.lazy.OrderRepository;
import springlab.relations.Database;
import springlab.relations.SqlLog;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    @Test
    void theNumberOfQueriesFollowsTheNumberOfCustomers() {
        assertThat(queriesWithCustomers(100)).isEqualTo(101);
        assertThat(queriesWithCustomers(3)).isEqualTo(4);
        // Test data with one customer makes the problem almost invisible.
        assertThat(queriesWithCustomers(1)).isEqualTo(2);
    }

    @Test
    void anEntityGraphLoadsTheCustomersInTheSameQuery() {
        try (var app = start(Database.empty(), LazyApp.class)) {
            SqlLog.clear();
            app.getBean(OrderRepository.class).findByOrderById();

            assertThat(SqlLog.statements()).singleElement().asString().contains("join customer");
        }
    }

    @Test
    void anEagerRelationIsAlsoLoadedWhenOneOrderIsFetchedById() {
        try (var app = start(Database.empty(), EagerApp.class)) {
            SqlLog.clear();
            app.getBean(springlab.onequeryorahundred.eager.OrderRepository.class).findById(1L);

            assertThat(SqlLog.statements()).singleElement().asString().contains("join customer");
        }
    }

    @Test
    void eagerCustomersAreAllLoadedBeforeAnybodyReadsOne() {
        try (var app = start(Database.empty(), EagerApp.class)) {
            SqlLog.clear();
            app.getBean(springlab.onequeryorahundred.eager.OrderRepository.class)
                    .findAllByOrderById();

            assertThat(SqlLog.statements()).hasSize(101);
        }
    }

    private static int queriesWithCustomers(int customers) {
        Database database = Database.empty();
        try (var app = new SpringApplicationBuilder(LazyApp.class, FindAll.class)
                .run(database.settings(OneQueryOrAHundredTest.V1))) {
            database.sql()
                    .sql("update orders set customer_id = 1 + (id - 1) % ?")
                    .param(customers)
                    .update();
            SqlLog.clear();
            app.getBean(FindAll.class).rows();
            return SqlLog.statements().size();
        }
    }

    private static ConfigurableApplicationContext start(Database database, Class<?> application) {
        return new SpringApplicationBuilder(application)
                .run(database.settings(OneQueryOrAHundredTest.V1));
    }
}
