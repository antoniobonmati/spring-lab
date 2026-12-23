package springlab.documentitfromthecode;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    @Test
    void theDocumentKnowsTheTypesOfTheAnswer() throws Exception {
        try (var app = Shop.start(List.of(ShopApp.class, ThrowsStatus.class))) {
            var product = Shop.document(app).get("components").get("schemas").get("Product")
                    .get("properties");

            var document = Shop.document(app);
            assertThat(document.get("paths").propertyNames())
                    .containsExactlyInAnyOrder("/products", "/products/{id}");
            assertThat(document.get("paths").get("/products/{id}").get("get").get("parameters")
                            .get(0).get("name").asString())
                    .isEqualTo("id");
            assertThat(product.get("id").get("type").asString()).isEqualTo("integer");
            assertThat(product.get("name").get("type").asString()).isEqualTo("string");
        }
    }

    @Test
    void anAnnotationAddsWordsForThePersonReading() throws Exception {
        try (var app = Shop.start(List.of(ShopApp.class, Annotated.class))) {
            var operation = Shop.document(app).get("paths").get("/products/{id}").get("get");

            assertThat(operation.get("summary").asString()).isEqualTo("One product");
            assertThat(operation.get("responses").get("404").get("description").asString())
                    .isEqualTo("No such product");
        }
    }

    @Test
    void aPropertyTurnsTheDocumentOff() throws Exception {
        try (var app = Shop.start(
                List.of(ShopApp.class, ThrowsStatus.class), "--springdoc.api-docs.enabled=false")) {
            assertThat(Shop.get(app, "/v3/api-docs").statusCode()).isEqualTo(404);
        }
    }
}
