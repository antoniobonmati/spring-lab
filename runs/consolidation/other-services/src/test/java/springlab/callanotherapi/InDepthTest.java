package springlab.callanotherapi;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import springlab.otherservices.OtherSide;
import springlab.otherservices.Shop;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    @Test
    void a4xxAndA5xxAreDifferentExceptionsThatKeepTheAnswer() {
        try (var other = OtherSide.start(exchange -> new OtherSide.Reply(
                Integer.parseInt(exchange.getRequestURI().getPath().substring(1)), "why"))) {
            var client = RestClient.create(other.url());

            var missing = catchThrowable(() -> client.get().uri("/404").retrieve()
                    .body(String.class));
            var broken = catchThrowable(() -> client.get().uri("/503").retrieve()
                    .body(String.class));

            assertThat(missing).isInstanceOf(HttpClientErrorException.class);
            assertThat(broken).isInstanceOf(HttpServerErrorException.class);
            assertThat(((RestClientResponseException) broken).getResponseBodyAsString())
                    .isEqualTo("why");
        }
    }

    @Test
    void nobodyListeningIsAnExceptionWithNoStatus() {
        String url;
        try (var other = OtherSide.start(exchange -> new OtherSide.Reply(200, "{}"))) {
            url = other.url();
        }

        var failure = catchThrowable(() -> RestClient.create(url).get().uri("/").retrieve()
                .body(String.class));

        assertThat(failure).isInstanceOf(ResourceAccessException.class)
                .isNotInstanceOf(RestClientResponseException.class);
    }

    @Test
    void aFieldTheRecordDoesNotHaveIsIgnored() {
        try (var app = start()) {
            var builder = app.getBean(RestClient.Builder.class);
            try (var other = OtherSide.start(exchange -> new OtherSide.Reply(200,
                    "{\"product\":1,\"left\":4,\"shelf\":\"B2\"}"))) {
                var stock = builder.baseUrl(other.url()).build().get().uri("/")
                        .retrieve().body(Stock.class);

                assertThat(stock).isEqualTo(new Stock(1, 4));
            }
        }
    }

    @Test
    void everyoneWhoAsksForABuilderGetsANewOne() {
        try (var app = start()) {
            assertThat(app.getBean(RestClient.Builder.class))
                    .isNotSameAs(app.getBean(RestClient.Builder.class));
        }
    }

    private static org.springframework.context.ConfigurableApplicationContext start() {
        return Shop.start(List.of(ShopApp.class));
    }
}
