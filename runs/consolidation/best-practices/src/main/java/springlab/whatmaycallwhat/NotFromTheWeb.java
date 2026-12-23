package springlab.whatmaycallwhat;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.lang.ArchRule;

/** Forbids one way: from the web straight to the data. */
public class NotFromTheWeb {

    public static final ArchRule RULE = noClasses()
            .that().resideInAPackage("..web..")
            .should().dependOnClassesThat().resideInAPackage("..data..");
}
