package springlab.letthedatabasesayno;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Connection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.builder.SpringApplicationBuilder;
import springlab.Recording;
import springlab.testing.Database;
import springlab.testing.Database.Script;

/** Sends the same sign-up twice at the same moment to each version, and records what happened. */
class LetTheDatabaseSayNoTest {

    /** How many requests reached their insert together, their answers and the rows left behind. */
    record Run(int waitingToInsert, List<Integer> statuses, int rows) {}

    /**
     * What two requests did, and how many of them still held the lock of an earlier read while
     * they waited: only a transaction that spans the read and the insert keeps it.
     */
    record Race(Run run, int insideOneTransaction) {}

    private static final String EMAIL = "ana@example.com";
    private static final String V1 = "letthedatabasesayno/v1";
    private static final String UNIQUE = "letthedatabasesayno/unique";

    @Test
    void recordsTwoSignUpsAtTheSameMoment() throws Exception {
        Race check = signUps(List.of(V1), CheckThenSave.class);
        Race transaction = signUps(List.of(V1), InOneTransaction.class);
        Race unique = signUps(List.of(V1, UNIQUE), CheckThenSave.class);
        Race handled = signUps(List.of(V1, UNIQUE), CheckThenSave.class, TakenEmail.class);

        assertThat(check.run()).isEqualTo(new Run(2, List.of(201, 201), 2));
        assertThat(check.insideOneTransaction()).isZero();
        // The transaction was real, and it did not help.
        assertThat(transaction.run()).isEqualTo(new Run(2, List.of(201, 201), 2));
        assertThat(transaction.insideOneTransaction()).isEqualTo(2);
        assertThat(unique.run()).isEqualTo(new Run(2, List.of(201, 500), 1));
        assertThat(handled.run()).isEqualTo(new Run(2, List.of(201, 409), 1));

        Map<String, Object> runs = new LinkedHashMap<>();
        runs.put("check", check.run());
        runs.put("transaction", transaction.run());
        runs.put("unique", unique.run());
        runs.put("handled", handled.run());

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("email", EMAIL);
        recording.put("runs", runs);
        recording.put("controller", Recording.source(SignUpController.class));
        recording.put("checkThenSave", Recording.source(CheckThenSave.class));
        recording.put("inOneTransaction", Recording.source(InOneTransaction.class));
        recording.put("takenEmail", Recording.source(TakenEmail.class));
        recording.put("v1", Script.of(V1 + "/V1__create_account.sql"));
        recording.put("v2", Script.of(UNIQUE + "/V2__unique_email.sql"));
        recording.put("lower", Script.of("letthedatabasesayno/lower/V3__unique_lower_email.sql"));
        recording.put("check", Script.of("letthedatabasesayno/check/V3__check_email.sql"));
        recording.put("booking", Script.of("letthedatabasesayno/buildit/V4__create_booking.sql"));
        recording.put("bookingController", Recording.source(BookingController.class));
        Recording.save("let-the-database-say-no", recording);
    }

    private static Race signUps(List<String> folders, Class<?> signUp, Class<?>... more)
            throws Exception {
        Database database = Database.empty();
        var builder = new SpringApplicationBuilder(SignUpApp.class, SignUpController.class, signUp);
        if (more.length > 0) builder.sources(more);
        try (var app = builder.run(database.connection(folders.toArray(String[]::new)))) {
            String root = "http://127.0.0.1:" + app.getEnvironment().getProperty("local.server.port");
            return twice(database, "account", URI.create(root + "/accounts?email=" + EMAIL));
        }
    }

    /**
     * Sends the same POST twice at the same moment. Until both have reached their insert, the
     * table can be read but not written.
     */
    static Race twice(Database database, String table, URI address) throws Exception {
        var post = HttpRequest.newBuilder(address)
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();
        try (Connection gate = database.dataSource().getConnection();
                var statement = gate.createStatement();
                var http = HttpClient.newHttpClient()) {
            gate.setAutoCommit(false);
            statement.execute("lock table " + table + " in exclusive mode");
            var first = http.sendAsync(post, HttpResponse.BodyHandlers.discarding());
            var second = http.sendAsync(post, HttpResponse.BodyHandlers.discarding());

            int waiting = 0;
            long deadline = System.nanoTime() + 10_000_000_000L;
            while (waiting < 2 && System.nanoTime() < deadline) {
                Thread.sleep(20);
                waiting = count(database, "select count(*) from pg_locks "
                        + "where relation = '" + table + "'::regclass and not granted");
            }
            int stillReading = count(database, "select count(*) from pg_locks r "
                    + "join pg_locks w on w.pid = r.pid and w.relation = r.relation "
                    + "where r.relation = '" + table + "'::regclass "
                    + "and r.mode = 'AccessShareLock' and r.granted and not w.granted");
            gate.commit();

            List<Integer> statuses =
                    List.of(first.get().statusCode(), second.get().statusCode()).stream()
                            .sorted()
                            .toList();
            int rows = count(database, "select count(*) from " + table);
            return new Race(new Run(waiting, statuses, rows), stillReading);
        }
    }

    private static int count(Database database, String query) {
        return database.sql().sql(query).query(Integer.class).single();
    }
}
