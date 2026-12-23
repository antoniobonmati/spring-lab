package springlab.twobeansofonetype;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @SpringBootConfiguration
    @EnableAutoConfiguration
    static class Web {}

    /** Steps 1 and 2 have no qualifier yet. */
    @RestController
    static class ByParameterName {
        private final Greeter greeter;

        ByParameterName(Greeter spanish) {
            this.greeter = spanish;
        }

        @GetMapping("/greet")
        String greet() {
            return greeter.greet();
        }
    }

    @Configuration
    static class NoPrimary {
        @Bean
        Greeter english() {
            return () -> "Hello";
        }

        @Bean
        Greeter spanish() {
            return () -> "Hola";
        }
    }

    @Test
    void step1TheParameterNameChooses() throws Exception {
        assertThat(greet(NoPrimary.class, ByParameterName.class)).isEqualTo("Hola");
    }

    @Test
    void step2PrimaryBeatsTheName() throws Exception {
        assertThat(greet(Greeters.class, ByParameterName.class)).isEqualTo("Hello");
    }

    @Test
    void step3TheQualifierBringsItBack() throws Exception {
        assertThat(greet(Greeters.class, GreetController.class)).isEqualTo("Hola");
    }

    private static String greet(Class<?> greeters, Class<?> controller) throws Exception {
        try (var app = new SpringApplicationBuilder(Web.class, greeters, controller).run("--server.address=127.0.0.1", "--server.port=0");
                var http = HttpClient.newHttpClient()) {
            var get = HttpRequest.newBuilder(URI.create("http://127.0.0.1:"
                            + app.getEnvironment().getProperty("local.server.port") + "/greet"))
                    .build();
            return http.send(get, HttpResponse.BodyHandlers.ofString()).body();
        }
    }
}
