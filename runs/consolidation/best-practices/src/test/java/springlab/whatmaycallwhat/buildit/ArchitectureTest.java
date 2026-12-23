package springlab.whatmaycallwhat.buildit;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;

class ArchitectureTest {

    static final ArchRule RULE = classes()
            .that().haveSimpleNameEndingWith("Repository")
            .should().onlyHaveDependentClassesThat()
            .haveNameMatching(".*(Service|Repository)");

    @Test
    void onlyServicesUseRepositories() {
        // Your application's own package.
        RULE.check(new ClassFileImporter()
                .importPackages("springlab.whatmaycallwhat.buildit"));
    }
}
