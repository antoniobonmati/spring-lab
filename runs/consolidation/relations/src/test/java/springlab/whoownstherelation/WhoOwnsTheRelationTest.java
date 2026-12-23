package springlab.whoownstherelation;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import springlab.Recording;
import springlab.relations.Database;
import springlab.relations.SqlLog;

/** Adds one line to an order in three ways, and records what the database then holds. */
class WhoOwnsTheRelationTest {

    /** A row of order_line, without its id. The order is null when the row has none. */
    record Row(String product, Long orderId) {}

    /**
     * How many lines the order had in the method that added one, how many it has for whoever
     * loads it next, the rows left behind and the SQL of the change.
     */
    record Run(int inMethod, int nextLoad, List<Row> rows, List<String> statements) {}

    static final String V1 = "whoownstherelation/v1";
    static final String PRODUCT = "Grinder";

    @Test
    void recordsOneNewLineAddedInThreeWays() throws Exception {
        Run list = run(AddToList.class);
        Run owner = run(SetOrder.class);
        Run both = run(AddBoth.class);

        assertThat(list.inMethod()).isEqualTo(4);
        assertThat(list.nextLoad()).isEqualTo(3);
        assertThat(list.rows()).hasSize(4).last().isEqualTo(new Row(PRODUCT, null));
        for (Run linked : List.of(owner, both)) {
            assertThat(linked.inMethod()).isEqualTo(4);
            assertThat(linked.nextLoad()).isEqualTo(4);
            assertThat(linked.rows()).hasSize(4).last().isEqualTo(new Row(PRODUCT, 1L));
        }
        assertThat(list.statements()).anyMatch(sql -> sql.startsWith("insert into order_line"));

        Map<String, Object> runs = new LinkedHashMap<>();
        runs.put("list", list);
        runs.put("owner", owner);
        runs.put("both", both);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("product", PRODUCT);
        recording.put("runs", runs);
        recording.put("order", Recording.source(Order.class));
        recording.put("orderLine", Recording.source(OrderLine.class));
        recording.put("addToList", Recording.source(AddToList.class));
        recording.put("setOrder", Recording.source(SetOrder.class));
        recording.put("addBoth", Recording.source(AddBoth.class));
        recording.put("notNull", Files.readString(Path.of(
                        "src/main/resources/db/whoownstherelation/notnull/V2__order_required.sql"))
                .strip());
        recording.put("migration", Files.readString(Path.of(
                        "src/main/resources/db/whoownstherelation/buildit/V1__create_books.sql"))
                .strip());
        recording.put("book",
                Recording.source(springlab.whoownstherelation.buildit.Book.class));
        recording.put("review",
                Recording.source(springlab.whoownstherelation.buildit.Review.class));
        recording.put("reviewService",
                Recording.source(springlab.whoownstherelation.buildit.ReviewService.class));
        recording.put("reviewController",
                Recording.source(springlab.whoownstherelation.buildit.ReviewController.class));
        Recording.save("who-owns-the-relation", recording);
    }

    private static Run run(Class<? extends LineAdder> adder) {
        Database database = Database.empty();
        try (var app = new SpringApplicationBuilder(OrderApp.class, adder, SqlLog.class)
                .web(WebApplicationType.NONE)
                .run(database.settings(V1))) {
            SqlLog.clear();
            int inMethod = app.getBean(adder).add(1, PRODUCT);
            List<String> statements = SqlLog.statements();
            var orders = app.getBean(OrderRepository.class);
            int nextLoad = new TransactionTemplate(app.getBean(PlatformTransactionManager.class))
                    .execute(status -> orders.findById(1L).orElseThrow().getLines().size());
            return new Run(inMethod, nextLoad, rows(database), statements);
        }
    }

    static List<Row> rows(Database database) {
        return database.sql()
                .sql("select product, order_id from order_line order by id")
                .query((row, number) -> new Row(
                        row.getString("product"), row.getObject("order_id", Long.class)))
                .list();
    }
}
