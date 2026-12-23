package springlab.savedwithoutsave;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import springlab.testing.Database;
import springlab.testing.SqlLog;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @Test
    void theSalePriceIsAnsweredAndNothingIsUpdated() throws Exception {
        Database database = Database.empty();
        try (var app = SavedWithoutSaveTest.start(database, UntouchedDiscount.class, true)) {
            assertThat(SavedWithoutSaveTest.get(app, "/products/1/sale-price")).isEqualTo(8);
            assertThat(SavedWithoutSaveTest.stored(database)).isEqualTo(10);
            assertThat(SqlLog.statements()).noneMatch(sql -> sql.startsWith("update"));
        }
    }
}
