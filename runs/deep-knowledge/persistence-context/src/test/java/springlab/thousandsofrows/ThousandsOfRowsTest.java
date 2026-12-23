package springlab.thousandsofrows;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.groups.Tuple.tuple;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import java.util.stream.IntStream;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.data.jpa.repository.JpaRepository;
import springlab.Recording;
import springlab.testing.Database;

/** Imports thousands of products with three kinds of id, at once and in chunks, and counts. */
class ThousandsOfRowsTest {

    static final int ROWS = 5_000;

    /** One statement, the rows each call carried and how many such calls there were. */
    record Statement(String sql, int rows, int calls) {}

    /** The calls made, the most entities held at once, the flushes and the rows in the table. */
    record Run(int calls, int mostHeld, long flushes, int stored, List<Statement> statements) {}

    @Test
    void recordsEveryCall() throws Exception {
        Map<String, Object> runs = new LinkedHashMap<>();
        Map<String, Run> identity = both(IdentityProductRepository.class, "identity_product",
                i -> new IdentityProduct("Product " + i));
        Map<String, Run> sequence = both(SequenceProductRepository.class, "sequence_product",
                i -> new SequenceProduct("Product " + i));
        Map<String, Run> assigned = both(AssignedProductRepository.class, "assigned_product",
                i -> new AssignedProduct(i, "Product " + i));
        runs.put("identity", identity);
        runs.put("sequence", sequence);
        runs.put("assigned", assigned);

        for (Map<String, Run> byLoop : List.of(identity, sequence, assigned)) {
            byLoop.values().forEach(run -> assertThat(run.stored()).isEqualTo(ROWS));
            // Chunks change what is held, not what is sent.
            assertThat(byLoop.get("chunks").statements()).isEqualTo(byLoop.get("saveAll").statements());
            assertThat(byLoop.get("saveAll").mostHeld()).isEqualTo(ROWS);
            assertThat(byLoop.get("chunks").mostHeld()).isEqualTo(50);
            assertThat(byLoop.get("saveAll").flushes()).isEqualTo(1);
            // The flush at commit finds nothing left, and is not counted.
            assertThat(byLoop.get("chunks").flushes()).isEqualTo(100);
        }
        // IDENTITY: the database gives the id on insert, so no insert can wait for a batch.
        assertThat(identity.get("saveAll").calls()).isEqualTo(5_000);
        assertThat(identity.get("saveAll").statements()).extracting(Statement::rows).containsOnly(1);
        assertThat(sequence.get("saveAll").calls()).isEqualTo(201);
        assertThat(sequence.get("saveAll").statements())
                .extracting(Statement::rows, Statement::calls)
                .containsExactly(tuple(1, 101), tuple(50, 100));
        // An id you set: each save first looks for a row with that id.
        assertThat(assigned.get("saveAll").calls()).isEqualTo(5_100);
        assertThat(assigned.get("saveAll").statements())
                .extracting(Statement::rows, Statement::calls)
                .containsExactly(tuple(1, 5_000), tuple(50, 100));

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("rows", ROWS);
        recording.put("runs", runs);
        recording.put("importer", Recording.source(Importer.class));
        recording.put("identity", Recording.source(IdentityProduct.class));
        recording.put("sequence", Recording.source(SequenceProduct.class));
        recording.put("assigned", Recording.source(AssignedProduct.class));
        recording.put("properties", BuildItTest.PROPERTIES);
        recording.put("ticket", Recording.source(springlab.thousandsofrows.buildit.Ticket.class));
        recording.put("ticketRepository", Recording.source(springlab.thousandsofrows.buildit.TicketRepository.class));
        recording.put("ticketImport", Recording.source(springlab.thousandsofrows.buildit.TicketImport.class));
        Recording.save("thousands-of-rows", recording);
    }

    static ConfigurableApplicationContext start(Database database, Class<?> app, Class<?>[] classes, String... more) {
        var settings = new ArrayList<>(List.of("--spring.jpa.hibernate.ddl-auto=create"));
        settings.addAll(List.of(more));
        var context = new SpringApplicationBuilder(app)
                .sources(classes)
                .initializers(c -> c.getBeanFactory().registerSingleton("calls", Calls.watch()))
                .web(WebApplicationType.NONE)
                .run(database.settings(settings.toArray(String[]::new)));
        Calls.entities = context.getBean(EntityManager.class);
        Calls.clear();
        return context;
    }

    private static <T> Map<String, Run> both(
            Class<? extends JpaRepository<T, Long>> repository, String table, IntFunction<T> row) {
        Map<String, Run> runs = new LinkedHashMap<>();
        runs.put("saveAll", run(repository, table, row, false));
        runs.put("chunks", run(repository, table, row, true));
        return runs;
    }

    private static <T> Run run(
            Class<? extends JpaRepository<T, Long>> repository, String table, IntFunction<T> row, boolean chunks) {
        Database database = Database.empty();
        try (var app = start(database, App.class, new Class<?>[] {Importer.class},
                "--spring.jpa.properties.hibernate.jdbc.batch_size=50",
                "--spring.jpa.properties.hibernate.generate_statistics=true")) {
            var products = app.getBean(repository);
            var statistics = app.getBean(EntityManagerFactory.class).unwrap(SessionFactory.class).getStatistics();
            List<T> rows = IntStream.rangeClosed(1, ROWS).mapToObj(row).toList();
            statistics.clear();
            Calls.clear();
            var importer = app.getBean(Importer.class);
            if (chunks) {
                importer.inChunks(products, rows);
            } else {
                importer.atOnce(products, rows);
            }
            return new Run(
                    Calls.MADE.size(),
                    Calls.mostHeld,
                    statistics.getFlushCount(),
                    database.sql().sql("select count(*) from " + table).query(Integer.class).single(),
                    statements(Calls.MADE));
        }
    }

    /** The calls, put together when the same statement carried the same number of rows. */
    static List<Statement> statements(List<Calls.Call> calls) {
        Map<Calls.Call, Integer> counted = new LinkedHashMap<>();
        calls.forEach(call -> counted.merge(call, 1, Integer::sum));
        return counted.entrySet().stream()
                .map(entry -> new Statement(entry.getKey().sql(), entry.getKey().rows(), entry.getValue()))
                .toList();
    }
}
