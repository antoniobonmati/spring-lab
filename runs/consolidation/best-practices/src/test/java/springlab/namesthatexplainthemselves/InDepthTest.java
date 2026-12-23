package springlab.namesthatexplainthemselves;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.annotation.Bean;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import springlab.bestpractices.Javac;
import tools.jackson.databind.json.JsonMapper;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    record Product(String fullName) {}

    /** The name says controller; nothing tells Spring. */
    static class OrderController {
        @GetMapping("/orders")
        String orders() {
            return "none";
        }
    }

    @RestController
    static class Renamed {
        @GetMapping("/products/{id}")
        String one(@PathVariable long productId) {
            return "Mug";
        }
    }

    static class Clock {
        @Bean
        String openingHours() {
            return "9 to 5";
        }
    }

    @Test
    void theNameOfAClassMakesItNothing() throws Exception {
        try (var app = Shop.start(ShopApp.class, OrderController.class)) {
            assertThat(Shop.get(app, "/orders").statusCode()).isEqualTo(404);
        }
    }

    @Test
    void aPathVariableIsFoundByTheSameName() throws Exception {
        try (var app = Shop.start(ShopApp.class, Renamed.class)) {
            assertThat(Shop.get(app, "/products/1").statusCode()).isEqualTo(500);
        }
    }

    @Test
    void theNamesOfARecordAreTheNamesInTheJson() {
        try (var app = Shop.start(ShopApp.class)) {
            assertThat(app.getBean(JsonMapper.class).writeValueAsString(new Product("Mug")))
                    .isEqualTo("{\"fullName\":\"Mug\"}");
        }
    }

    @Test
    void theNameOfABeanMethodIsTheNameOfTheBean() {
        try (var app = Shop.start(ShopApp.class, Clock.class)) {
            assertThat(app.getBean("openingHours")).isEqualTo("9 to 5");
        }
    }

    @Test
    void withoutTheParameterNamesInTheClassSpringCannotKnowThem(@TempDir Path folder)
            throws Exception {
        Path source = Files.writeString(folder.resolve("Plain.java"), """
                import org.springframework.web.bind.annotation.GetMapping;
                import org.springframework.web.bind.annotation.RequestParam;
                import org.springframework.web.bind.annotation.RestController;

                @RestController
                public class Plain {
                    @GetMapping("/products")
                    String find(@RequestParam String q) {
                        return q;
                    }
                }
                """);
        // The Java compiler leaves parameter names out unless it is told -parameters.
        assertThat(Javac.compile(source, folder)).isEmpty();

        try (var loader = new URLClassLoader(new URL[] {folder.toUri().toURL()});
                var app = Shop.start(ShopApp.class, loader.loadClass("Plain"))) {
            assertThat(Shop.get(app, "/products?q=mug").statusCode()).isEqualTo(500);
        }
    }
}
