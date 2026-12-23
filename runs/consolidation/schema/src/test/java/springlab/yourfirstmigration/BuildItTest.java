package springlab.yourfirstmigration;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import springlab.testing.Database;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @Test
    void twoFilesInDbMigrationLeaveTwoRowsHoweverOftenItStarts() {
        Database database = Database.empty();
        for (int start = 1; start <= 2; start++) {
            // No setting says where the migrations are: db/migration is where Flyway looks.
            database.start(ShopApp.class);

            assertThat(database.sql()
                            .sql("select version || ' ' || success from flyway_schema_history "
                                    + "order by installed_rank")
                            .query(String.class)
                            .list())
                    .isEqualTo(List.of("1 true", "2 true"));
        }
        assertThat(database.columns("book")).containsExactly("id", "title", "author");
    }
}
