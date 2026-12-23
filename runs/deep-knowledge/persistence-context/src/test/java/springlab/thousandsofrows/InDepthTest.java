package springlab.thousandsofrows;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.groups.Tuple.tuple;

import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionTemplate;
import springlab.testing.Database;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    private static final String BATCH = "--spring.jpa.properties.hibernate.jdbc.batch_size=50";

    /** Saves 100 orders, one line each, order, line, order, line, and gives the calls made. */
    private static List<ThousandsOfRowsTest.Statement> ordersAndLines(String... settings) {
        try (var app = ThousandsOfRowsTest.start(Database.empty(), App.class, new Class<?>[0], settings)) {
            var entities = app.getBean(EntityManager.class);
            app.getBean(TransactionTemplate.class).executeWithoutResult(status ->
                    IntStream.rangeClosed(1, 100).forEach(i -> {
                        var order = new SequenceProduct("Order " + i);
                        entities.persist(order);
                        entities.persist(new Line(order.getId()));
                    }));
            return ThousandsOfRowsTest.statements(Calls.MADE).stream()
                    .filter(statement -> statement.sql().startsWith("insert"))
                    .toList();
        }
    }

    @Test
    void alternatingTwoEntitiesBreaksEveryBatch() {
        assertThat(ordersAndLines(BATCH))
                .extracting(ThousandsOfRowsTest.Statement::rows, ThousandsOfRowsTest.Statement::calls)
                .containsExactly(tuple(1, 100), tuple(1, 100));
    }

    @Test
    void orderInsertsPutsThemBackTogether() {
        assertThat(ordersAndLines(BATCH, "--spring.jpa.properties.hibernate.order_inserts=true"))
                .extracting(ThousandsOfRowsTest.Statement::rows, ThousandsOfRowsTest.Statement::calls)
                .containsExactly(tuple(50, 2), tuple(50, 2));
    }

    @Test
    void theSettingIsNotOnByItself() {
        try (var app = ThousandsOfRowsTest.start(Database.empty(), App.class, new Class<?>[] {Importer.class})) {
            var products = app.getBean(SequenceProductRepository.class);
            var rows = IntStream.rangeClosed(1, 100).mapToObj(i -> new SequenceProduct("P" + i)).toList();
            Calls.clear();
            app.getBean(Importer.class).atOnce(products, rows);
            assertThat(ThousandsOfRowsTest.statements(Calls.MADE))
                    .filteredOn(statement -> statement.sql().startsWith("insert"))
                    .extracting(ThousandsOfRowsTest.Statement::rows, ThousandsOfRowsTest.Statement::calls)
                    .containsExactly(tuple(1, 100));
        }
    }

    @Test
    void persistWithAnAssignedIdDoesNotLookFirst() {
        try (var app = ThousandsOfRowsTest.start(Database.empty(), App.class, new Class<?>[0], BATCH)) {
            var entities = app.getBean(EntityManager.class);
            app.getBean(TransactionTemplate.class).executeWithoutResult(status ->
                    IntStream.rangeClosed(1, 100).forEach(i -> entities.persist(new AssignedProduct(i, "P" + i))));
            assertThat(ThousandsOfRowsTest.statements(Calls.MADE))
                    .extracting(ThousandsOfRowsTest.Statement::rows, ThousandsOfRowsTest.Statement::calls)
                    .containsExactly(tuple(50, 2));
        }
    }

    @Test
    void anIdTakenByARolledBackRowIsNotHandedOutAgain() {
        try (var app = ThousandsOfRowsTest.start(Database.empty(), App.class, new Class<?>[0])) {
            var entities = app.getBean(EntityManager.class);
            var transaction = app.getBean(TransactionTemplate.class);
            var first = new SequenceProduct("first");
            transaction.executeWithoutResult(status -> {
                entities.persist(first);
                status.setRollbackOnly();
            });
            var second = new SequenceProduct("second");
            transaction.executeWithoutResult(status -> entities.persist(second));

            assertThat(first.getId()).isEqualTo(1);
            assertThat(second.getId()).isEqualTo(2);
        }
    }
}
