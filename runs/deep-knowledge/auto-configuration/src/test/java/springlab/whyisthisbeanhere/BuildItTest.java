package springlab.whyisthisbeanhere;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

/** Proves that the "Now build it" solution does what "You are done when" says. */
@ExtendWith(OutputCaptureExtension.class)
class BuildItTest {

    @Test
    void step1WithTwoDataSourcesThereIsNoJdbcTemplate(CapturedOutput output) {
        var app = new SpringApplicationBuilder(App.class, TwoDataSources.class, DatabaseController.class);
        assertThatThrownBy(() -> app.run("--server.address=127.0.0.1", "--server.port=0"))
                .isInstanceOf(RuntimeException.class);
        assertThat(output.getOut()).contains("required a bean of type 'org.springframework.jdbc.core.JdbcTemplate'");
    }

    @Test
    void step2WithOnePrimaryItAnswersFromTheOrdersDatabase() throws Exception {
        try (var app = new SpringApplicationBuilder(App.class, OnePrimary.class, DatabaseController.class)
                        .run("--server.address=127.0.0.1", "--server.port=0");
                var http = HttpClient.newHttpClient()) {
            var get = HttpRequest.newBuilder(URI.create("http://127.0.0.1:"
                            + app.getEnvironment().getProperty("local.server.port") + "/database"))
                    .build();
            assertThat(http.send(get, HttpResponse.BodyHandlers.ofString()).body()).isEqualTo("ORDERS");
        }
    }
}
