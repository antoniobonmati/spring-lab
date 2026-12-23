package springlab.yourfirstmigration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static springlab.yourfirstmigration.YourFirstMigrationTest.tables;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import springlab.testing.Database;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    private static final String V1 = "yourfirstmigration/v1";

    @Test
    void aRestartWithTheSameFilesRunsNothing() {
        Database database = Database.empty();
        database.start(ShopApp.class, V1);
        var ran = database.sql().sql("select installed_on from flyway_schema_history")
                .query(String.class)
                .list();

        database.start(ShopApp.class, V1);

        assertThat(database.sql().sql("select installed_on from flyway_schema_history")
                        .query(String.class)
                        .list())
                .isEqualTo(ran)
                .hasSize(1);
    }

    @Test
    void aDatabaseThatNeverRanTheOldFileTakesTheEditedOne() {
        Database database = Database.empty();

        database.start(ShopApp.class, "yourfirstmigration/column-in-v1");

        assertThat(tables(database).columns()).containsExactly("id", "name", "price");
    }

    @Test
    void repairAcceptsTheChangedFileWithoutRunningIt() {
        Database database = Database.empty();
        database.start(ShopApp.class, V1);

        Flyway.configure()
                .dataSource(database.dataSource())
                .locations("classpath:db/yourfirstmigration/column-in-v1")
                .load()
                .repair();
        database.start(ShopApp.class, "yourfirstmigration/column-in-v1");

        assertThat(tables(database).columns()).containsExactly("id", "name");
    }

    @Test
    void aFileWithOneUnderscoreIsIgnored() {
        Database database = Database.empty();

        database.start(ShopApp.class, V1, "yourfirstmigration/one-underscore");

        assertThat(tables(database).history()).hasSize(1);
        assertThat(tables(database).columns()).containsExactly("id", "name");
    }

    @Test
    void aDatabaseThatAlreadyHasTablesStopsTheApplication() {
        Database database = databaseWithATable();

        assertThatThrownBy(() -> database.start(ShopApp.class, V1))
                .hasStackTraceContaining("Found non-empty schema(s)")
                .hasStackTraceContaining("no schema history table");
    }

    @Test
    void withBaselineOnMigrateItStartsAndSkipsVersionOne() {
        Database database = databaseWithATable();

        new SpringApplicationBuilder(ShopApp.class)
                .web(WebApplicationType.NONE)
                .properties("spring.flyway.baseline-on-migrate=true")
                .run(database.connection(V1))
                .close();

        assertThat(database.sql().sql("select type from flyway_schema_history")
                        .query(String.class)
                        .list())
                .containsExactly("BASELINE");
        assertThat(database.columns("product")).isEmpty();
    }

    private static Database databaseWithATable() {
        Database database = Database.empty();
        database.sql().sql("create table old_stock (name text)").update();
        return database;
    }
}
