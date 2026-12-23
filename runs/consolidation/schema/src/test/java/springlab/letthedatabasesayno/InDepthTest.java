package springlab.letthedatabasesayno;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import springlab.testing.Database;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    private static final String V1 = "letthedatabasesayno/v1";
    private static final String UNIQUE = "letthedatabasesayno/unique";

    @Test
    void theConstraintAlsoRefusesAScriptThatNeverCallsTheApplication() {
        Database database = migrated(V1, UNIQUE);
        insert(database, "ana@example.com");

        assertThatThrownBy(() -> insert(database, "ana@example.com"))
                .isInstanceOf(DuplicateKeyException.class)
                .hasMessageContaining("account_email_key");
    }

    @Test
    void uniqueComparesExactlyUnlessTheIndexSaysLower() {
        Database exact = migrated(V1, UNIQUE);
        insert(exact, "ana@example.com");
        insert(exact, "Ana@example.com");
        assertThat(accounts(exact)).isEqualTo(2);

        Database lower = migrated(V1, UNIQUE, "letthedatabasesayno/lower");
        insert(lower, "ana@example.com");
        assertThatThrownBy(() -> insert(lower, "Ana@example.com"))
                .isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void nullsAreNotDuplicatesAndEveryUniqueColumnThrowsTheSameException() {
        Database database = migrated(V1, UNIQUE, "letthedatabasesayno/nickname");
        insert(database, "ana@example.com");
        insert(database, "ben@example.com");
        assertThat(accounts(database)).isEqualTo(2);

        database.sql().sql("update account set nickname = 'ace' where email like 'ana%'").update();

        assertThatThrownBy(() -> database.sql()
                        .sql("update account set nickname = 'ace' where email like 'ben%'")
                        .update())
                .isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void aTableThatAlreadyHasDuplicatesRefusesTheConstraint() {
        Database database = migrated(V1);
        insert(database, "ana@example.com");
        insert(database, "ana@example.com");

        assertThatThrownBy(() -> database.start(SignUpApp.class, V1, UNIQUE))
                .hasStackTraceContaining("could not create unique index \"account_email_key\"");
    }

    @Test
    void aCheckRefusesAValueThatBreaksItsRule() {
        Database database = migrated(V1, "letthedatabasesayno/check");

        assertThatThrownBy(() -> insert(database, "ana"))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("account_email_check");
    }

    private static Database migrated(String... folders) {
        Database database = Database.empty();
        database.start(SignUpApp.class, folders);
        return database;
    }

    private static void insert(Database database, String email) {
        database.sql().sql("insert into account (email) values (?)").param(email).update();
    }

    private static int accounts(Database database) {
        return database.sql().sql("select count(*) from account").query(Integer.class).single();
    }
}
