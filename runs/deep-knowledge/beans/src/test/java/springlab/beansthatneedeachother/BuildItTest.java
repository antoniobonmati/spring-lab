package springlab.beansthatneedeachother;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import springlab.beansthatneedeachother.lazy.InvoiceService;
import springlab.beansthatneedeachother.lazy.OrderController;
import springlab.beansthatneedeachother.lazy.OrderService;

/** Proves that the "Now build it" solution does what "You are done when" says. */
@ExtendWith(OutputCaptureExtension.class)
class BuildItTest {

    @Test
    void step1TwoConstructorsThatNeedEachOtherDoNotStart(CapturedOutput output) {
        var app = new SpringApplicationBuilder(
                        App.class,
                        springlab.beansthatneedeachother.constructors.OrderService.class,
                        springlab.beansthatneedeachother.constructors.InvoiceService.class)
                .web(WebApplicationType.NONE);
        assertThatThrownBy(app::run).isInstanceOf(RuntimeException.class);
        assertThat(output.getOut()).contains("form a cycle", "┌─────┐");
    }

    @Test
    void step2WithLazyItStartsAndAnswers() throws Exception {
        try (var app = new SpringApplicationBuilder(
                                App.class, OrderService.class, InvoiceService.class, OrderController.class)
                        .run("--server.address=127.0.0.1", "--server.port=0");
                var http = HttpClient.newHttpClient()) {
            var get = HttpRequest.newBuilder(URI.create("http://127.0.0.1:"
                            + app.getEnvironment().getProperty("local.server.port") + "/orders/1/invoice"))
                    .build();
            assertThat(http.send(get, HttpResponse.BodyHandlers.ofString()).body())
                    .isEqualTo("Invoice for order 1");
        }
    }
}
