package springlab.changeatablethathasdata;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.core.NestedExceptionUtils;
import springlab.Recording;
import springlab.testing.Database;
import springlab.testing.Database.Script;

/** Runs each V2 on an empty database and on one with three customers, and records both. */
class ChangeATableThatHasDataTest {

    record Table(List<String> columns, List<List<String>> rows) {}

    record Start(boolean started, String error, Table after) {}

    record Run(Script v2, Start empty, Start production) {}

    static final String CUSTOMERS = """
            insert into customer (name, city) values
                ('Ana', 'Madrid'),
                ('Ben', 'Lyon'),
                ('Carla', 'Porto');""";

    private static final String V1 = "changeatablethathasdata/v1";

    @Test
    void recordsEachMigrationWithoutRowsAndWithThem() throws Exception {
        Map<String, Run> runs = new LinkedHashMap<>();
        runs.put("notNull", run("changeatablethathasdata/not-null"));
        runs.put("withDefault", run("changeatablethathasdata/default"));
        runs.put("fill", run("changeatablethathasdata/fill"));

        List<String> before = List.of("name", "city");
        List<String> after = List.of("name", "city", "country");
        Table three = new Table(
                before,
                List.of(List.of("Ana", "Madrid"), List.of("Ben", "Lyon"), List.of("Carla", "Porto")));

        // With no rows, all three pass.
        assertThat(runs.values())
                .extracting(Run::empty)
                .containsOnly(new Start(true, null, new Table(after, List.of())));
        assertThat(runs.get("notNull").production())
                .isEqualTo(new Start(
                        false,
                        "ERROR: column \"country\" of relation \"customer\" contains null values",
                        three));
        assertThat(runs.get("withDefault").production())
                .isEqualTo(new Start(true, null, new Table(after, List.of(
                        List.of("Ana", "Madrid", "unknown"),
                        List.of("Ben", "Lyon", "unknown"),
                        List.of("Carla", "Porto", "unknown")))));
        assertThat(runs.get("fill").production())
                .isEqualTo(new Start(true, null, new Table(after, List.of(
                        List.of("Ana", "Madrid", "ES"),
                        List.of("Ben", "Lyon", "FR"),
                        List.of("Carla", "Porto", "PT")))));

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("v1", Script.of(V1 + "/V1__create_customer.sql"));
        recording.put("customers", CUSTOMERS);
        recording.put("before", three);
        recording.put("runs", runs);
        recording.put("format", Script.of("changeatablethathasdata/buildit/V3__add_format.sql"));
        Recording.save("change-a-table-that-has-data", recording);
    }

    private static Run run(String folder) throws Exception {
        Database empty = Database.empty();
        empty.start(CustomerApp.class, V1);
        Database production = withThreeCustomers();
        return new Run(
                Script.of(folder + "/V2__add_country.sql"),
                start(empty, folder),
                start(production, folder));
    }

    static Database withThreeCustomers() {
        Database database = Database.empty();
        database.start(CustomerApp.class, V1);
        database.sql().sql(CUSTOMERS).update();
        return database;
    }

    private static Start start(Database database, String folder) {
        String error = null;
        try {
            database.start(CustomerApp.class, V1, folder);
        } catch (Exception failure) {
            error = NestedExceptionUtils.getMostSpecificCause(failure).getMessage().lines()
                    .findFirst()
                    .orElseThrow();
        }
        return new Start(error == null, error, table(database));
    }

    private static Table table(Database database) {
        List<String> columns = database.columns("customer").stream()
                .filter(column -> !column.equals("id"))
                .toList();
        List<List<String>> rows = database.sql()
                .sql("select " + String.join(", ", columns) + " from customer order by id")
                .query((row, number) -> {
                    List<String> values = new ArrayList<>();
                    for (String column : columns) values.add(row.getString(column));
                    return values;
                })
                .list();
        return new Table(columns, rows);
    }
}
