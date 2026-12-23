package springlab.everyrequestpassesafilter;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.context.annotation.Bean;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import springlab.Recording;
import springlab.security.Client;

/** The same three requests, without a sign-in, to three applications. Records how far each got. */
class EveryRequestPassesAFilterTest {

    /** One request: whether your method ran, whether /error was reached, and the answer. */
    record Call(String path, boolean ran, boolean errorPage, int status) {}

    private static final List<String> REACHED = new CopyOnWriteArrayList<>();

    /** Watches which controllers Spring MVC calls. It takes no part in the answers. */
    static class Watch implements HandlerInterceptor {

        @Bean
        WebMvcConfigurer watching() {
            return new WebMvcConfigurer() {
                @Override
                public void addInterceptors(InterceptorRegistry registry) {
                    registry.addInterceptor(Watch.this);
                }
            };
        }

        @Override
        public boolean preHandle(
                HttpServletRequest request, HttpServletResponse response, Object handler) {
            if (handler instanceof HandlerMethod method) {
                REACHED.add(method.getBeanType().getSimpleName());
            }
            return true;
        }
    }

    @Test
    void recordsHowFarEachRequestGets() throws Exception {
        List<Call> starter = run();
        List<Call> open = run(OpenProducts.class);
        List<Call> errors = run(OpenProductsAndErrors.class);

        assertThat(starter).containsExactly(
                new Call("/products", false, false, 401),
                new Call("/products/99", false, false, 401),
                new Call("/nowhere", false, false, 401));
        assertThat(open).containsExactly(
                new Call("/products", true, false, 200),
                // The method ran and threw 404, and the error page was refused.
                new Call("/products/99", true, false, 401),
                new Call("/nowhere", false, false, 401));
        assertThat(errors).containsExactly(
                new Call("/products", true, false, 200),
                new Call("/products/99", true, true, 404),
                new Call("/nowhere", false, true, 401));

        Map<String, Object> runs = new LinkedHashMap<>();
        runs.put("starter", starter);
        runs.put("open", open);
        runs.put("errors", errors);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("dependency", dependency());
        recording.put("controller", Recording.source(ProductController.class));
        recording.put("open", Recording.source(OpenProducts.class));
        recording.put("errors", Recording.source(OpenProductsAndErrors.class));
        recording.put("bookRules",
                Recording.source(springlab.everyrequestpassesafilter.buildit.BookRules.class));
        recording.put("bookController",
                Recording.source(springlab.everyrequestpassesafilter.buildit.BookController.class));
        Recording.save("every-request-passes-a-filter", recording);
    }

    private static List<Call> run(Class<?>... rules) throws Exception {
        List<Class<?>> sources = new ArrayList<>(List.of(
                ShopApp.class, ProductController.class, Watch.class));
        sources.addAll(List.of(rules));
        List<Call> calls = new ArrayList<>();
        try (var app = Client.start(sources.toArray(Class<?>[]::new))) {
            for (String path : List.of("/products", "/products/99", "/nowhere")) {
                REACHED.clear();
                int status = Client.send(app, "GET", path).statusCode();
                calls.add(new Call(
                        path,
                        REACHED.contains("ProductController"),
                        REACHED.contains("BasicErrorController"),
                        status));
            }
        }
        return calls;
    }

    /** The lines of this module's pom.xml that add Spring Security. */
    private static String dependency() throws Exception {
        var block = Pattern.compile(
                        "<dependency>\\s*<groupId>org.springframework.boot</groupId>\\s*"
                                + "<artifactId>spring-boot-starter-security</artifactId>\\s*</dependency>")
                .matcher(Files.readString(Path.of("pom.xml")));
        assertThat(block.find()).isTrue();
        return block.group().replaceAll("\n\t\t\t", "\n    ").replace("\n\t\t", "\n");
    }
}
