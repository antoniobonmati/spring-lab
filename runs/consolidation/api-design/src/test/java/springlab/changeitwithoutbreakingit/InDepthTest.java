package springlab.changeitwithoutbreakingit;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    @Test
    void aFieldTheReaderDoesNotKnowIsIgnored() {
        try (var app = Shop.start(ShopApp.class, Renamed.class, List.of())) {
            var product = app.getBean(JsonMapper.class).readValue(
                    "{\"id\":1,\"name\":\"Mug\",\"price\":10,\"colour\":\"red\"}",
                    ProductV1.class);

            assertThat(product).isEqualTo(new ProductV1(1, "Mug", 10));
        }
    }

    @Test
    void aVersionNoMethodHasIsRefused() throws Exception {
        try (var app = Shop.start(ShopApp.class, Versioned.class, Shop.HEADER_AND_DEFAULT)) {
            assertThat(Shop.get(app, "/products", "3").statusCode()).isEqualTo(400);
        }
    }

    @Test
    void theVersionCanComeInTheQuery() throws Exception {
        var query = List.of("spring.mvc.apiversion.use.query-parameter=version");
        try (var app = Shop.start(ShopApp.class, Versioned.class, query)) {
            assertThat(Shop.get(app, "/products?version=2", null).body()).contains("title");
        }
    }
}
