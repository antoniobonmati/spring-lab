package springlab.oneplaceforerrors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.HandlerExceptionResolver;
import org.springframework.web.servlet.ModelAndView;
import springlab.Recording;
import springlab.Web;
import tools.jackson.databind.json.JsonMapper;

/** Sends four requests that go wrong to four versions of the error class. */
@ExtendWith(OutputCaptureExtension.class)
class OnePlaceForErrorsTest {

    @SpringBootConfiguration
    @EnableAutoConfiguration
    static class App {}

    /** Sees every exception first and leaves it to the others. */
    static class Seen implements HandlerExceptionResolver, Ordered {

        private volatile String last;

        @Override
        public ModelAndView resolveException(
                HttpServletRequest request, HttpServletResponse response, Object handler, Exception exception) {
            last = exception.getClass().getSimpleName();
            return null;
        }

        @Override
        public int getOrder() {
            return HIGHEST_PRECEDENCE;
        }
    }

    /** "detail" is null when the response was no ProblemDetail. */
    record Exchange(String version, String method, String path, String thrown, int status, String detail) {}

    private static final List<List<String>> REQUESTS = List.of(
            List.of("GET", "/books/99"),
            List.of("GET", "/authors/99"),
            List.of("DELETE", "/books/1"),
            List.of("GET", "/nothing"));

    @Test
    void recordsWhoAnswersEachFailure() throws Exception {
        List<Exchange> exchanges = new ArrayList<>();
        ask(exchanges, "none", BookController.class, AuthorController.class);
        ask(exchanges, "own", BookController.class, AuthorController.class,
                springlab.oneplaceforerrors.own.ApiErrors.class);
        ask(exchanges, "all", BookController.class, AuthorController.class,
                springlab.oneplaceforerrors.all.ApiErrors.class);
        ask(exchanges, "base", BookController.class, AuthorController.class,
                springlab.oneplaceforerrors.base.ApiErrors.class);

        String missing = "NotFoundException";
        String method = "HttpRequestMethodNotSupportedException";
        String path = "NoResourceFoundException";
        String wrong = "Something went wrong.";
        assertThat(exchanges)
                .extracting(Exchange::version, Exchange::thrown, Exchange::status, Exchange::detail)
                .containsExactly(
                        tuple("none", missing, 500, null),
                        tuple("none", missing, 500, null),
                        tuple("none", method, 405, null),
                        tuple("none", path, 404, null),
                        tuple("own", missing, 404, "There is no book 99"),
                        tuple("own", missing, 404, "There is no author 99"),
                        tuple("own", method, 405, null),
                        tuple("own", path, 404, null),
                        tuple("all", missing, 404, "There is no book 99"),
                        tuple("all", missing, 404, "There is no author 99"),
                        tuple("all", method, 500, wrong),
                        tuple("all", path, 500, wrong),
                        tuple("base", missing, 404, "There is no book 99"),
                        tuple("base", missing, 404, "There is no author 99"),
                        tuple("base", method, 405, "Method 'DELETE' is not supported."),
                        tuple("base", path, 404, "No static resource nothing."));

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("exchanges", exchanges);
        recording.put("exception", Recording.source(NotFoundException.class));
        recording.put("books", Recording.source(BookController.class));
        recording.put("authors", Recording.source(AuthorController.class));
        recording.put("own", Recording.source(springlab.oneplaceforerrors.own.ApiErrors.class));
        recording.put("all", Recording.source(springlab.oneplaceforerrors.all.ApiErrors.class));
        recording.put("base", Recording.source(springlab.oneplaceforerrors.base.ApiErrors.class));
        recording.put("solutionException",
                Recording.source(springlab.oneplaceforerrors.buildit.BookNotFoundException.class));
        recording.put("solutionController",
                Recording.source(springlab.oneplaceforerrors.buildit.BookController.class));
        recording.put("solution", Recording.source(springlab.oneplaceforerrors.buildit.ApiErrors.class));
        Recording.save("one-place-for-errors", recording);
    }

    @RestController
    static class Disk {
        @GetMapping("/disk")
        String disk() {
            throw new IllegalStateException("the disk is full");
        }
    }

    @RestController
    static class Choosy {
        @GetMapping("/choosy")
        String choosy() {
            throw new NotFoundException("nothing");
        }

        @ExceptionHandler(NotFoundException.class)
        ProblemDetail own(NotFoundException exception) {
            return ProblemDetail.forStatusAndDetail(HttpStatus.GONE, "the controller's own");
        }
    }

    /** "In depth": a controller's own handler comes first. */
    @Test
    void theControllersOwnHandlerWins() throws Exception {
        try (var app = Web.start(App.class, Choosy.class, springlab.oneplaceforerrors.all.ApiErrors.class)) {
            var response = Web.send(app, "GET", "/choosy");

            assertThat(response.statusCode()).isEqualTo(410);
            assertThat(response.body()).contains("the controller's own");
        }
    }

    /** "In depth": what a catch-all handles is no longer in the log. */
    @Test
    void aCatchAllKeepsTheErrorOutOfTheLog(CapturedOutput output) throws Exception {
        try (var app = Web.start(App.class, Disk.class, springlab.oneplaceforerrors.all.ApiErrors.class)) {
            assertThat(Web.send(app, "GET", "/disk").statusCode()).isEqualTo(500);
        }
        assertThat(output).doesNotContain("the disk is full");

        try (var app = Web.start(App.class, Disk.class)) {
            assertThat(Web.send(app, "GET", "/disk").statusCode()).isEqualTo(500);
        }
        assertThat(output).contains("java.lang.IllegalStateException: the disk is full");
    }

    /** "Now build it": your 404, Spring's own statuses, and a logged 500. */
    @Test
    void theSolutionAnswersEachKindOfFailure(CapturedOutput output) throws Exception {
        try (var app = Web.start(
                App.class,
                Disk.class,
                springlab.oneplaceforerrors.buildit.BookController.class,
                springlab.oneplaceforerrors.buildit.ApiErrors.class)) {
            var missing = Web.send(app, "GET", "/books/99");
            assertThat(missing.statusCode()).isEqualTo(404);
            assertThat(missing.body()).contains("\"detail\":\"There is no book 99\"");
            assertThat(Web.send(app, "DELETE", "/books/1").statusCode()).isEqualTo(405);
            assertThat(Web.send(app, "GET", "/disk").statusCode()).isEqualTo(500);
            assertThat(output).contains("java.lang.IllegalStateException: the disk is full");
        }
    }

    private static void ask(List<Exchange> exchanges, String version, Class<?>... classes) throws Exception {
        var all = new ArrayList<Class<?>>(List.of(App.class, Seen.class));
        all.addAll(List.of(classes));
        try (var app = Web.start(all.toArray(Class<?>[]::new))) {
            for (var request : REQUESTS) {
                exchanges.add(send(app, version, request.get(0), request.get(1)));
            }
        }
    }

    private static Exchange send(ConfigurableApplicationContext app, String version, String method, String path)
            throws Exception {
        var seen = app.getBean(Seen.class);
        seen.last = null;
        var response = Web.send(app, method, path);
        var detail = JsonMapper.shared().readTree(response.body()).get("detail");
        return new Exchange(
                version, method, path, seen.last, response.statusCode(), detail == null ? null : detail.asString());
    }
}
