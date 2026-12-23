package springlab.whatmaycallwhat;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

import com.tngtech.archunit.lang.ArchRule;

/** Names who may use the data, so every other way is refused. */
public class OnlyFromServices {

    public static final ArchRule RULE = classes()
            .that().resideInAPackage("..data..")
            .should().onlyHaveDependentClassesThat()
            .resideInAnyPackage("..service..", "..data..");
}
