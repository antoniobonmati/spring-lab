package springlab.startfaster;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import springlab.startfasterbuildit.App;
import springlab.startfasterbuildit.Mail;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @Test
    void lazyOrNotAMissingMailHostStopsTheStart() {
        var app = new SpringApplicationBuilder(App.class)
                .sources(Mail.class)
                .web(WebApplicationType.NONE);

        assertThatThrownBy(() -> app.run(
                                "--spring.config.additional-location=classpath:lazy.properties",
                                "--spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration")
                        .close())
                .hasStackTraceContaining("mail.host");
    }
}
