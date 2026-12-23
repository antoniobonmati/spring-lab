package springlab.whichsettingwins;

import static org.assertj.core.api.Assertions.assertThat;
import static springlab.whichsettingwins.WhichSettingWinsTest.ARGUMENT;
import static springlab.whichsettingwins.WhichSettingWinsTest.VARIABLE;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    @Test
    void aProfileFileOutsideBeatsThePlainOneOutside() throws Exception {
        var setup = WhichSettingWinsTest.setup();
        setup.outside.put("application-prod.properties", "greeting=prod outside\n");
        assertThat(Launch.start(setup).logged()).isEqualTo("prod outside");
    }

    @Test
    void aSystemPropertyBeatsAVariableAndJsonBeatsBoth() throws Exception {
        var setup = WhichSettingWinsTest.setup();
        setup.variables.put("GREETING", VARIABLE);
        setup.jvm.add("-Dgreeting=system");
        assertThat(Launch.start(setup).logged()).isEqualTo("system");
        setup.variables.put("SPRING_APPLICATION_JSON", "{\"greeting\":\"json\"}");
        assertThat(Launch.start(setup).logged()).isEqualTo("json");
        setup.arguments.add("--greeting=" + ARGUMENT);
        assertThat(Launch.start(setup).logged()).isEqualTo(ARGUMENT);
    }

    @Test
    void propertiesBeatsYamlInTheSameLocation() throws Exception {
        var setup = WhichSettingWinsTest.setup();
        setup.outside.put("application.yaml", "greeting: yaml\n");
        assertThat(Launch.start(setup).logged()).isEqualTo(WhichSettingWinsTest.OUTSIDE);
    }

    @Test
    void anImportedFileBeatsTheFileThatImportsIt() throws Exception {
        var setup = WhichSettingWinsTest.setup();
        setup.outside.put("application.properties", "spring.config.import=extra.properties\ngreeting=importing\n");
        setup.outside.put("extra.properties", "greeting=imported\n");
        assertThat(Launch.start(setup).logged()).isEqualTo("imported");
    }

    @Configuration
    @PropertySource("classpath:annotated.properties")
    static class Annotated {}

    @Test
    void propertySourceOnAClassLosesToEveryConfigFile() throws Exception {
        var setup = new Launch.Setup();
        setup.classes.add(Annotated.class);
        setup.inJar.put("annotated.properties", "greeting=annotated\n");
        assertThat(Launch.start(setup).logged()).isEqualTo("annotated");
        setup.inJar.put("application.properties", "greeting=config\n");
        assertThat(Launch.start(setup).logged()).isEqualTo("config");
    }

    @Test
    void aVariableInCapitalsSetsADottedKey() throws Exception {
        var setup = new Launch.Setup();
        setup.variables.put("APP_GREETING", "dotted");
        setup.inJar.put("application.properties", "greeting=${app.greeting}\n");
        assertThat(Launch.start(setup).logged()).isEqualTo("dotted");
    }

    @Test
    void aStrongerFileThatDoesNotSetAKeyLeavesTheWeakerValue() throws Exception {
        var setup = WhichSettingWinsTest.setup();
        setup.outside.put("application.properties", "other=value\n");
        assertThat(Launch.start(setup).logged()).isEqualTo(WhichSettingWinsTest.JAR_PROD);
    }
}
