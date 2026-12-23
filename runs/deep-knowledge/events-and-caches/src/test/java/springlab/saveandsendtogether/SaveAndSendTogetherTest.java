package springlab.saveandsendtogether;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import springlab.Recording;
import springlab.testing.Database;
import springlab.testing.Jvm;

/** Kills the shop between its two writes, starts it again and counts what the warehouse got. */
class SaveAndSendTogetherTest {

    record Order(int id, String item) {}

    record Row(int id, String item, boolean sent) {}

    /** What the two systems hold at the end of one life of the shop. */
    record Holds(List<Order> orders, List<Row> outbox, List<String> warehouse) {}

    record Run(Holds afterTheCrash, Holds afterTheRestart) {}

    @Test
    void recordsAShopKilledBetweenItsTwoWrites() throws Exception {
        Map<String, Run> runs = new LinkedHashMap<>();
        runs.put("send", sendAfterCommit());
        runs.put("beforeSend", outboxDiesBeforeSending());
        runs.put("beforeMark", outboxDiesBeforeMarking());

        assertThat(runs.get("send").afterTheRestart().warehouse()).isEmpty();
        assertThat(runs.get("beforeSend").afterTheRestart().warehouse()).containsExactly("coffee");
        assertThat(runs.get("beforeMark").afterTheRestart().warehouse()).containsExactly("coffee", "coffee");
        runs.values().forEach(run -> assertThat(run.afterTheRestart().orders()).hasSize(1));
        assertThat(runs.get("beforeSend").afterTheCrash().outbox()).extracting(Row::sent).containsExactly(false);
        assertThat(runs.get("beforeMark").afterTheCrash().outbox()).extracting(Row::sent).containsExactly(false);
        assertThat(runs.get("beforeMark").afterTheCrash().warehouse()).containsExactly("coffee");
        assertThat(runs.get("beforeSend").afterTheRestart().outbox()).extracting(Row::sent).containsExactly(true);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("send", Recording.source(SendAfterCommit.class));
        recording.put("outbox", Recording.source(SaveToOutbox.class));
        recording.put("relay", Recording.source(Relay.class));
        recording.put("warehouse", Recording.source(Warehouse.class));
        recording.put("buildApp", Recording.source(springlab.saveandsendtogether.buildit.App.class));
        recording.put("buildShop", Recording.source(springlab.saveandsendtogether.buildit.Shop.class));
        recording.put("buildRelay", Recording.source(springlab.saveandsendtogether.buildit.Relay.class));
        recording.put("buildSchema", BuildItTest.resource("shop-schema.sql"));
        recording.put("buildProperties", BuildItTest.resource("shop.properties"));
        Recording.save("save-and-send-together", recording);
    }

    private static Run sendAfterCommit() {
        Database database = Database.empty();
        try (var warehouse = new FakeWarehouse()) {
            Class<?>[] shop = {SendAfterCommit.class, Warehouse.class, OrderAtStartup.class};
            try (var first = start(database, warehouse, with(shop, DieAfterCommit.class), "--order")) {
                assertThat(first.waitForExit()).as(first.output()).isOne();
            }
            Holds crashed = holds(database, warehouse);
            try (var second = start(database, warehouse, shop)) {
                // With nothing scheduled it starts, finds nothing to do and ends.
                assertThat(second.waitForExit()).as(second.output()).isZero();
            }
            return new Run(crashed, holds(database, warehouse));
        }
    }

    private static final Class<?>[] OUTBOX_SHOP = {
        SaveToOutbox.class, Relay.class, Warehouse.class, OrderAtStartup.class
    };

    private static Run outboxDiesBeforeSending() {
        Database database = Database.empty();
        try (var warehouse = new FakeWarehouse()) {
            // The relay would first run in an hour: the shop dies long before that.
            try (var first = start(
                    database, warehouse, with(OUTBOX_SHOP, DieAfterCommit.class), "--order", "--relay.delay=1h")) {
                assertThat(first.waitForExit()).as(first.output()).isOne();
            }
            Holds crashed = holds(database, warehouse);
            return new Run(crashed, restart(database, warehouse));
        }
    }

    private static Run outboxDiesBeforeMarking() {
        Database database = Database.empty();
        try (var warehouse = new FakeWarehouse()) {
            var first = new Jvm[1];
            // The warehouse has the message, and the shop dies before it hears so.
            warehouse.onMessage = () -> {
                first[0].close();
                return 202;
            };
            first[0] = start(database, warehouse, OUTBOX_SHOP, "--order");
            first[0].waitForExit();
            Holds crashed = holds(database, warehouse);
            warehouse.onMessage = () -> 202;
            return new Run(crashed, restart(database, warehouse));
        }
    }

    /** Starts the shop again and stops it once its outbox has nothing left to send. */
    private static Holds restart(Database database, FakeWarehouse warehouse) {
        try (var second = start(database, warehouse, OUTBOX_SHOP)) {
            await(() -> !second.isAlive()
                    || database.sql().sql("select count(*) from outbox where not sent").query(Integer.class).single() == 0);
            assertThat(second.isAlive()).as(second.output()).isTrue();
        }
        return holds(database, warehouse);
    }

    static void await(BooleanSupplier condition) {
        long deadline = System.nanoTime() + TimeUnit.MINUTES.toNanos(1);
        while (!condition.getAsBoolean()) {
            assertThat(System.nanoTime()).as("waited a minute").isLessThan(deadline);
            Thread.onSpinWait();
        }
    }

    private static Class<?>[] with(Class<?>[] classes, Class<?> more) {
        return Stream.concat(Arrays.stream(classes), Stream.of(more)).toArray(Class<?>[]::new);
    }

    static String[] settings(Database database, FakeWarehouse warehouse, String... more) {
        var settings = new ArrayList<>(Arrays.asList(database.settings(
                "--spring.sql.init.schema-locations=classpath:outbox-schema.sql",
                "--warehouse.url=" + warehouse.url())));
        // The tables are made once, by the first life.
        boolean made = database.sql()
                        .sql("select count(*) from information_schema.tables where table_name = 'orders'")
                        .query(Integer.class)
                        .single()
                == 1;
        settings.add("--spring.sql.init.mode=" + (made ? "never" : "always"));
        settings.addAll(List.of(more));
        return settings.toArray(String[]::new);
    }

    private static Jvm start(Database database, FakeWarehouse warehouse, Class<?>[] classes, String... more) {
        String names = Stream.concat(Stream.of(App.class), Arrays.stream(classes))
                .map(Class::getName)
                .collect(Collectors.joining(","));
        return Jvm.start(ShopProcess.class, with(names, settings(database, warehouse, more)));
    }

    private static String[] with(String first, String[] rest) {
        return Stream.concat(Stream.of(first), Arrays.stream(rest)).toArray(String[]::new);
    }

    private static Holds holds(Database database, FakeWarehouse warehouse) {
        return new Holds(
                database.sql().sql("select id, item from orders order by id").query(Order.class).list(),
                database.sql().sql("select id, item, sent from outbox order by id").query(Row.class).list(),
                List.copyOf(warehouse.messages));
    }
}
