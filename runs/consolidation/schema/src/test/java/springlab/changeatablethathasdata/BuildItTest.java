package springlab.changeatablethathasdata;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import springlab.testing.Database;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @Test
    void oldBooksArePaperbacksAndANewBookMustSayItsFormat() {
        Database database = Database.empty();
        database.start(CustomerApp.class, "migration");
        database.sql().sql("insert into book (title) values ('Emma'), ('Dune')").update();

        database.start(CustomerApp.class, "migration", "changeatablethathasdata/buildit");

        assertThat(database.sql().sql("select format from book").query(String.class).list())
                .containsExactly("paperback", "paperback");
        assertThatThrownBy(() -> database.sql()
                        .sql("insert into book (title) values ('Ulysses')")
                        .update())
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
