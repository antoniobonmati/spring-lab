package springlab.wheredoesitbegin;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.core.Ordered;
import org.springframework.core.PriorityOrdered;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.web.servlet.HandlerExceptionResolver;
import org.springframework.web.servlet.ModelAndView;
import springlab.Recording;
import springlab.transactions.Database;
import springlab.transactions.SqlLog;

/** Signs a student up through four paths, and records where each transaction began. */
class WhereDoesItBeginTest {

    /**
     * The calls that led to the failure, outermost first, with "proxy" where Spring's transaction
     * code stood between two of them; the name of the transaction that began, if any; and the
     * enrolments left.
     */
    record Run(List<String> path, String began, List<String> enrolled) {}

    static final String V1 = "wheredoesitbegin/v1";
    private static final String STUDENT = "Ana";

    @Test
    void recordsFourPathsToTheSameInsert() throws Exception {
        Run directly = run(Directly.class);
        Run sameClass = run(FromTheSameClass.class);
        Run annotated = run(CallerAnnotatedToo.class);
        Run otherBean = run(FromAnotherBean.class, Enroller.class);

        assertThat(directly).isEqualTo(new Run(
                List.of("SignUpController.signUp", "proxy", "Directly.signUp", "Billing.invoice"),
                "Directly.signUp",
                List.of()));
        // The annotation is there, and nothing stood between the two methods to read it.
        assertThat(sameClass).isEqualTo(new Run(
                List.of("SignUpController.signUp", "FromTheSameClass.signUp",
                        "FromTheSameClass.enrol", "Billing.invoice"),
                null,
                List.of(STUDENT)));
        assertThat(annotated).isEqualTo(new Run(
                List.of("SignUpController.signUp", "proxy", "CallerAnnotatedToo.signUp",
                        "CallerAnnotatedToo.enrol", "Billing.invoice"),
                "CallerAnnotatedToo.signUp",
                List.of()));
        assertThat(otherBean).isEqualTo(new Run(
                List.of("SignUpController.signUp", "FromAnotherBean.signUp", "proxy",
                        "Enroller.enrol", "Billing.invoice"),
                "Enroller.enrol",
                List.of()));

        Map<String, Object> runs = new LinkedHashMap<>();
        runs.put("directly", directly);
        runs.put("sameClass", sameClass);
        runs.put("annotated", annotated);
        runs.put("otherBean", otherBean);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("student", STUDENT);
        recording.put("runs", runs);
        recording.put("directly", Recording.source(Directly.class));
        recording.put("sameClass", Recording.source(FromTheSameClass.class));
        recording.put("annotated", Recording.source(CallerAnnotatedToo.class));
        recording.put("otherBean", Recording.source(FromAnotherBean.class));
        recording.put("enroller", Recording.source(Enroller.class));
        recording.put("controller", Recording.source(SignUpController.class));
        recording.put("billing", Recording.source(Billing.class));
        recording.put("migration", Files.readString(Path.of(
                        "src/main/resources/db/wheredoesitbegin/buildit/V1__create_book.sql"))
                .strip());
        recording.put("importService",
                Recording.source(springlab.wheredoesitbegin.buildit.ImportService.class));
        recording.put("importController",
                Recording.source(springlab.wheredoesitbegin.buildit.ImportController.class));
        Recording.save("where-does-it-begin", recording);
    }

    private static Run run(Class<?>... signUp) throws Exception {
        Database database = Database.empty();
        List<String> path = new ArrayList<>();
        var builder = new SpringApplicationBuilder(
                SchoolApp.class, SignUpController.class, Billing.class, SqlLog.class);
        builder.sources(signUp);
        try (var app = builder
                        .initializers(context -> context.getBeanFactory()
                                .registerSingleton("seeErrors", new SeeErrors(path)))
                        .run(database.settings(V1));
                var http = HttpClient.newHttpClient()) {
            SqlLog.clear();
            var response = http.send(
                    HttpRequest.newBuilder(URI.create("http://127.0.0.1:"
                                    + app.getEnvironment().getProperty("local.server.port")
                                    + "/enrolments?student=" + STUDENT))
                            .POST(HttpRequest.BodyPublishers.noBody())
                            .build(),
                    HttpResponse.BodyHandlers.discarding());
            assertThat(response.statusCode()).isEqualTo(500);
            String began = SqlLog.events().stream()
                    .filter(event -> event.kind().equals("begin"))
                    .map(SqlLog.Event::text)
                    .findFirst()
                    .orElse(null);
            List<String> enrolled = database.sql()
                    .sql("select student from enrolment")
                    .query(String.class)
                    .list();
            return new Run(path, began, enrolled);
        }
    }

    /** Reads, from the stack of the failure, which calls led to it. */
    private record SeeErrors(List<String> path) implements HandlerExceptionResolver, PriorityOrdered {

        @Override
        public ModelAndView resolveException(
                HttpServletRequest request,
                HttpServletResponse response,
                Object handler,
                Exception failure) {
            for (StackTraceElement frame : failure.getStackTrace()) {
                String type = frame.getClassName();
                if (type.equals(TransactionInterceptor.class.getName())
                        && frame.getMethodName().equals("invoke")) {
                    path.addFirst("proxy");
                } else if (type.startsWith("springlab.") && !type.contains("$$")) {
                    path.addFirst(type.substring(type.lastIndexOf('.') + 1)
                            + "." + frame.getMethodName());
                }
            }
            return null;
        }

        @Override
        public int getOrder() {
            return Ordered.HIGHEST_PRECEDENCE;
        }
    }
}
