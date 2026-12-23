package springlab.whowaitsforwhom;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import springlab.testing.Database;
import springlab.whowaitsforwhom.buildit.BookRunner;
import springlab.whowaitsforwhom.buildit.LockedAuthor;
import springlab.whowaitsforwhom.buildit.NewBook;

/** Proves that the "Now build it" solution does what "You are done when" says. */
@ExtendWith(OutputCaptureExtension.class)
class BuildItTest {

    @Test
    void aBookIsAddedWhileItsAuthorIsLocked(CapturedOutput output) {
        WhoWaitsForWhomTest.start(Database.empty(), LockedAuthor.class, NewBook.class, BookRunner.class).close();
        assertThat(output.getOut()).contains("book added while the author is locked");
    }
}
