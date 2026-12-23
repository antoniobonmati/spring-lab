package springlab.whatmaycallwhat.buildit;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import org.junit.jupiter.api.Test;

/**
 * The solution is itself a test, ArchitectureTest, and it passes on the solution's classes.
 * This proves the other half of "You are done when": it fails on a shortcut.
 */
class BuildItTest {

    @Test
    void theRuleNamesTheClassThatTookTheShortcut() {
        var shortcut = new ClassFileImporter().importPackages("springlab.whatmaycallwhat.direct", "springlab.whatmaycallwhat.data");

        assertThatThrownBy(() -> ArchitectureTest.RULE.check(shortcut))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("BookController");
    }
}
