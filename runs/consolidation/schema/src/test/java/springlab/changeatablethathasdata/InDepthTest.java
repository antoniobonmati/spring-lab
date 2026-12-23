package springlab.changeatablethathasdata;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static springlab.changeatablethathasdata.ChangeATableThatHasDataTest.withThreeCustomers;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import springlab.testing.Database;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    private static final String V1 = "changeatablethathasdata/v1";
    private static final String FILL = "changeatablethathasdata/fill";

    @Test
    void aFailedFileLeavesNothingBehindAndMayBeCorrected() {
        Database database = withThreeCustomers();

        // Two statements: the first would work, the second cannot.
        assertThatThrownBy(() -> database.start(CustomerApp.class, V1, "changeatablethathasdata/half"))
                .hasStackTraceContaining("contains null values");

        assertThat(database.columns("customer")).containsExactly("id", "name", "city");
        assertThat(versions(database)).containsExactly("1");

        database.start(CustomerApp.class, V1, FILL);

        assertThat(versions(database)).containsExactly("1", "2");
    }

    @Test
    void aDefaultAlsoFillsInForNewRowsThatForget() {
        Database database = withThreeCustomers();
        database.start(CustomerApp.class, V1, "changeatablethathasdata/default");

        database.sql().sql("insert into customer (name, city) values ('Dan', 'Oslo')").update();

        assertThat(database.sql()
                        .sql("select country from customer where name = 'Dan'")
                        .query(String.class)
                        .single())
                .isEqualTo("unknown");
    }

    @Test
    void withoutADefaultANewRowThatForgetsIsRefused() {
        Database database = withThreeCustomers();
        database.start(CustomerApp.class, V1, FILL);

        assertThatThrownBy(() -> database.sql()
                        .sql("insert into customer (name, city) values ('Dan', 'Oslo')")
                        .update())
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void oneRowLeftWithoutAValueStopsTheWholeFile() {
        Database database = withThreeCustomers();
        database.sql().sql("insert into customer (name, city) values ('Dan', 'Oslo')").update();

        assertThatThrownBy(() -> database.start(CustomerApp.class, V1, FILL))
                .hasStackTraceContaining("contains null values");

        assertThat(database.columns("customer")).containsExactly("id", "name", "city");
    }

    @Test
    void aRenamedColumnBreaksTheQueryThatUsesTheOldName() {
        Database database = withThreeCustomers();
        var oldQuery = database.sql().sql("select name from customer");
        assertThat(oldQuery.query(String.class).list()).hasSize(3);

        database.start(CustomerApp.class, V1, "changeatablethathasdata/rename");

        assertThatThrownBy(() -> oldQuery.query(String.class).list())
                .hasStackTraceContaining("column \"name\" does not exist");
    }

    private static List<String> versions(Database database) {
        return database.sql()
                .sql("select version from flyway_schema_history order by installed_rank")
                .query(String.class)
                .list();
    }
}
