package springlab.namesthatexplainthemselves;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.HandlerExceptionResolver;
import org.springframework.web.servlet.ModelAndView;
import springlab.Recording;

/** The same request, sent to the controller before and after three renames. */
class NamesThatExplainThemselvesTest {

    /**
     * The names in the code, the query parameter Spring looks for because of them, and what
     * the request then gets.
     */
    record Run(String className, String method, String wants, int status, String body,
            String error) {}

    /** Notes why a request failed, and leaves it to Spring as before. */
    static class Failure implements HandlerExceptionResolver, Ordered {

        static final AtomicReference<String> LAST = new AtomicReference<>();

        @Override
        public ModelAndView resolveException(HttpServletRequest request,
                HttpServletResponse response, Object handler, Exception exception) {
            LAST.set(exception.getMessage());
            return null;
        }

        @Override
        public int getOrder() {
            return HIGHEST_PRECEDENCE;
        }
    }

    static class NoteFailures {
        @Bean
        Failure failure() {
            return new Failure();
        }
    }

    private static final String MUGS = "[\"Mug\",\"Travel mug\"]";

    @Test
    void recordsWhatTheSameRequestGets() throws Exception {
        Run before = run(springlab.namesthatexplainthemselves.before.ProductController.class);
        Run classRenamed = run(springlab.namesthatexplainthemselves.classrenamed.ProductSearch.class);
        Run parameterRenamed = run(springlab.namesthatexplainthemselves.parameterrenamed.ProductController.class);
        Run pinned = run(springlab.namesthatexplainthemselves.pinned.ProductController.class);

        assertThat(before)
                .isEqualTo(new Run("ProductController", "get", "q", 200, MUGS, null));
        assertThat(classRenamed).isEqualTo(
                new Run("ProductSearch", "productsNamedLike", "q", 200, MUGS, null));
        assertThat(parameterRenamed.wants()).isEqualTo("searchText");
        assertThat(parameterRenamed.status()).isEqualTo(400);
        assertThat(parameterRenamed.error())
                .contains("Required request parameter 'searchText'");
        assertThat(pinned)
                .isEqualTo(new Run("ProductController", "get", "q", 200, MUGS, null));

        Map<String, Object> runs = new LinkedHashMap<>();
        runs.put("classRenamed", classRenamed);
        runs.put("parameterRenamed", parameterRenamed);
        runs.put("pinned", pinned);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("request", "GET /products?q=mug");
        recording.put("runs", runs);
        recording.put("before", Recording.source(springlab.namesthatexplainthemselves.before.ProductController.class));
        recording.put("classRenamed", Recording.source(springlab.namesthatexplainthemselves.classrenamed.ProductSearch.class));
        recording.put("parameterRenamed",
                Recording.source(springlab.namesthatexplainthemselves.parameterrenamed.ProductController.class));
        recording.put("pinned", Recording.source(springlab.namesthatexplainthemselves.pinned.ProductController.class));
        recording.put("bookController",
                Recording.source(springlab.namesthatexplainthemselves.buildit.BookController.class));
        Recording.save("names-that-explain-themselves", recording);
    }

    private static Run run(Class<?> controller) throws Exception {
        var method = controller.getDeclaredMethods();
        var get = java.util.Arrays.stream(method)
                .filter(each -> !each.isSynthetic()).findFirst().orElseThrow();
        var parameter = get.getParameters()[0];
        String inAnnotation = parameter.getAnnotation(RequestParam.class).value();
        String wants = inAnnotation.isEmpty() ? parameter.getName() : inAnnotation;

        Failure.LAST.set(null);
        try (var app = Shop.start(ShopApp.class, controller, NoteFailures.class)) {
            var response = Shop.get(app, "/products?q=mug");
            int status = response.statusCode();
            return new Run(controller.getSimpleName(), get.getName(), wants, status,
                    status == 200 ? response.body() : null, Failure.LAST.get());
        }
    }
}
