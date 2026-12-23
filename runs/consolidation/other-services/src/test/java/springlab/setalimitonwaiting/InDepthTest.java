package springlab.setalimitonwaiting;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.boot.tomcat.autoconfigure.TomcatServerProperties;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.registry.ImportHttpServices;
import springlab.otherservices.Shop;

/** Proves what the lesson says around its run. */
class InDepthTest {

    interface Stocks {
        @GetExchange("/stock/1")
        String stock();
    }


    @SpringBootConfiguration
    @EnableAutoConfiguration
    @ImportHttpServices(group = "warehouse", types = Stocks.class)
    static class TwoServices {}

    @Test
    void tomcatWorksOn200RequestsAtATimeUnlessToldOtherwise() {
        try (var app = Shop.start(List.of(ShopApp.class))) {
            assertThat(app.getBean(TomcatServerProperties.class).getThreads().getMax())
                    .isEqualTo(200);
        }
    }

    @Test
    void springBootSetsNoLimitOfItsOwn() {
        try (var app = Shop.start(List.of(ShopApp.class))) {
            var settings = app.getBean(HttpClientSettings.class);

            assertThat(settings.readTimeout()).isNull();
            assertThat(settings.connectTimeout()).isNull();
        }
    }

    @Test
    void reachingAndWaitingHaveTheirOwnSettings() {
        try (var app = Shop.start(List.of(ShopApp.class),
                "spring.http.clients.connect-timeout=2s",
                "spring.http.clients.read-timeout=5s")) {
            var settings = app.getBean(HttpClientSettings.class);

            assertThat(settings.connectTimeout()).isEqualTo(Duration.ofSeconds(2));
            assertThat(settings.readTimeout()).isEqualTo(Duration.ofSeconds(5));
        }
    }

    @Test
    void givingUpDoesNotStopTheOtherSide() throws Exception {
        try (var warehouse = new SlowWarehouse();
                var app = Shop.start(List.of(ShopApp.class),
                        "spring.http.clients.read-timeout=1s")) {
            var client = app.getBean(RestClient.Builder.class).baseUrl(warehouse.url()).build();

            var failure = catchThrowable(() -> client.post().uri("/orders").retrieve()
                    .body(String.class));

            assertThat(failure).isInstanceOf(ResourceAccessException.class);
            warehouse.awaitArrived(1);
            warehouse.letGo();
            warehouse.awaitAnswered(1);
        }
    }

    @Test
    void anInterfaceClientCanHaveALimitOfItsOwn() {
        try (var warehouse = new SlowWarehouse();
                var app = Shop.start(List.of(TwoServices.class),
                        "spring.http.serviceclient.warehouse.base-url=" + warehouse.url(),
                        "spring.http.serviceclient.warehouse.read-timeout=1s")) {

            var failure = catchThrowable(() -> app.getBean(Stocks.class).stock());

            assertThat(failure).isInstanceOf(ResourceAccessException.class);
        }
    }
}
