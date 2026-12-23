package springlab.whatmaycallwhat;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import org.junit.jupiter.api.Test;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    @Test
    void aRuleThatFindsNoClassToCheckFails() {
        var classes = new ClassFileImporter().importPackages("springlab.whatmaycallwhat");
        var mistyped = noClasses()
                .that().resideInAPackage("..wbe..")
                .should().dependOnClassesThat().resideInAPackage("..data..");

        assertThatThrownBy(() -> mistyped.check(classes))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("failed to check any classes");
    }
}
