package springlab.allofitornoneofit;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.builder.SpringApplicationBuilder;
import springlab.Recording;
import springlab.transactions.Database;
import springlab.transactions.SqlLog;
import springlab.transactions.SqlLog.Event;

/** Sends money to a closed account in three ways, and records where the money is. */
class AllOfItOrNoneOfItTest {

    record Account(String owner, int balance) {}

    record Run(int status, List<Event> transaction, List<Account> accounts) {}

    static final String V1 = "allofitornoneofit/v1";

    @Test
    void recordsATransferThatFailsHalfway() throws Exception {
        Run none = run(NoTransaction.class);
        Run one = run(OneTransaction.class);
        Run caught = run(CatchesInside.class);

        List<Account> half = List.of(new Account("Ana", 70), new Account("Ben", 50));
        List<Account> untouched = List.of(new Account("Ana", 100), new Account("Ben", 50));

        assertThat(none).isEqualTo(new Run(500, List.of(), half));
        assertThat(one).isEqualTo(new Run(500, List.of(
                new Event("begin", "OneTransaction.send"),
                new Event("rollback", "OneTransaction.send")), untouched));
        // The transaction committed what had been done, and the client was told all was well.
        assertThat(caught).isEqualTo(new Run(200, List.of(
                new Event("begin", "CatchesInside.send"),
                new Event("commit", "CatchesInside.send")), half));

        Map<String, Object> runs = new LinkedHashMap<>();
        runs.put("none", none);
        runs.put("one", one);
        runs.put("caught", caught);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("before", untouched);
        recording.put("runs", runs);
        recording.put("noTransaction", Recording.source(NoTransaction.class));
        recording.put("oneTransaction", Recording.source(OneTransaction.class));
        recording.put("catchesInside", Recording.source(CatchesInside.class));
        recording.put("controller", Recording.source(TransferController.class));
        recording.put("migration", Files.readString(Path.of(
                        "src/main/resources/db/allofitornoneofit/buildit/V1__create_library.sql"))
                .strip());
        recording.put("lending",
                Recording.source(springlab.allofitornoneofit.buildit.LendingService.class));
        recording.put("loans",
                Recording.source(springlab.allofitornoneofit.buildit.LoanController.class));
        Recording.save("all-of-it-or-none-of-it", recording);
    }

    private static Run run(Class<? extends Transfers> transfers) throws Exception {
        Database database = Database.empty();
        try (var app = new SpringApplicationBuilder(
                                BankApp.class, TransferController.class, transfers, SqlLog.class)
                        .run(database.settings(V1));
                var http = HttpClient.newHttpClient()) {
            SqlLog.clear();
            var response = http.send(
                    HttpRequest.newBuilder(URI.create("http://127.0.0.1:"
                                    + app.getEnvironment().getProperty("local.server.port")
                                    + "/transfers?from=Ana&to=Ben&amount=30"))
                            .POST(HttpRequest.BodyPublishers.noBody())
                            .build(),
                    HttpResponse.BodyHandlers.discarding());
            return new Run(response.statusCode(), SqlLog.events(), accounts(database));
        }
    }

    static List<Account> accounts(Database database) {
        return database.sql()
                .sql("select owner, balance from account order by owner")
                .query(Account.class)
                .list();
    }
}
