package springlab.whoownstherelation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import springlab.relations.Database;
import springlab.whoownstherelation.nocascade.NoCascade;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    private static final String NOT_NULL = "whoownstherelation/notnull";

    @Test
    void aRequiredColumnMakesTheMistakeFailInsteadOfSavingALineWithNoOrder() {
        Database database = Database.empty();
        // Both folders: the tables, and then the column made required.
        String folders = WhoOwnsTheRelationTest.V1 + ",classpath:db/" + NOT_NULL;
        try (var app = start(database, folders, OrderApp.class, AddToList.class)) {
            assertThatThrownBy(() -> app.getBean(AddToList.class).add(1, "Grinder"))
                    .isInstanceOf(DataIntegrityViolationException.class)
                    .hasMessageContaining("order_id");
            assertThat(WhoOwnsTheRelationTest.rows(database)).hasSize(3);
        }
    }

    @Test
    void withoutACascadeAddingToTheListSavesNothing() {
        Database database = Database.empty();
        try (var app = start(database, WhoOwnsTheRelationTest.V1, NoCascade.class)) {
            var manager = app.getBean(EntityManager.class);
            inTransaction(app, () -> manager.find(NoCascade.Order.class, 1L)
                    .lines
                    .add(new NoCascade.Line()));

            assertThat(WhoOwnsTheRelationTest.rows(database)).hasSize(3);
        }
    }

    @Test
    void removingALineFromTheListKeepsItsRow() {
        Database database = Database.empty();
        try (var app = start(database, WhoOwnsTheRelationTest.V1, OrderApp.class)) {
            var orders = app.getBean(OrderRepository.class);
            inTransaction(app, () -> orders.findById(1L).orElseThrow().getLines().removeFirst());

            assertThat(WhoOwnsTheRelationTest.rows(database))
                    .hasSize(3)
                    .allMatch(row -> row.orderId() == 1);
        }
    }

    @Test
    void withOrphanRemovalTakingALineOutOfTheListDeletesItsRow() {
        Database database = Database.empty();
        try (var app = start(database, WhoOwnsTheRelationTest.V1, NoCascade.class)) {
            var manager = app.getBean(EntityManager.class);
            inTransaction(app, () -> manager.find(NoCascade.OwningOrder.class, 1L)
                    .lines
                    .removeFirst());

            assertThat(WhoOwnsTheRelationTest.rows(database)).hasSize(2);
        }
    }

    @Test
    void aListThatWasAlreadyLoadedDoesNotHearAboutSetOrder() {
        Database database = Database.empty();
        try (var app = start(database, WhoOwnsTheRelationTest.V1, OrderApp.class)) {
            var orders = app.getBean(OrderRepository.class);
            var lines = app.getBean(OrderLineRepository.class);
            inTransaction(app, () -> {
                Order order = orders.findById(1L).orElseThrow();
                assertThat(order.getLines()).hasSize(3);

                OrderLine line = new OrderLine("Grinder");
                line.setOrder(order);
                lines.save(line);

                assertThat(order.getLines()).hasSize(3);
                return null;
            });
            assertThat(WhoOwnsTheRelationTest.rows(database)).hasSize(4);
        }
    }

    private static void inTransaction(
            ConfigurableApplicationContext app, java.util.function.Supplier<Object> work) {
        new TransactionTemplate(app.getBean(PlatformTransactionManager.class))
                .execute(status -> work.get());
    }

    private static ConfigurableApplicationContext start(
            Database database, String folders, Class<?>... sources) {
        return new SpringApplicationBuilder(sources)
                .web(WebApplicationType.NONE)
                .run(database.settings(folders));
    }
}
