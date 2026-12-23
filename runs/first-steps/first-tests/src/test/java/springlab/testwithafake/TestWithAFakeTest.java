package springlab.testwithafake;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.withSettings;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.boot.SpringBootVersion;
import springlab.Recording;
import springlab.VisitorTests;
import springlab.VisitorTests.Result;
import springlab.Web;
import springlab.testwithafake.library.BookRepository;
import springlab.testwithafake.library.BookService;

/** Runs three tests of one service against a mock of its repository. */
class TestWithAFakeTest {

    /** One thing the service asked the mock, and what the mock answered. */
    record Call(String asked, String answered) {}

    record Run(String test, Result result, List<Call> calls) {}

    @Test
    void recordsWhatTheMockAnswersInEachTest() throws Exception {
        Run counts = new Run("counts", only("counts"), calls(books -> {}, service -> {
            service.add("Emma");
            service.count();
        }));
        Run asks = new Run("asks", only("asks"), calls(books -> {}, service -> service.add("Emma")));
        Run told = new Run("told", only("told"), calls(
                books -> Mockito.doReturn(true).when(books).existsByTitle("Emma"),
                service -> service.add("Emma")));

        assertThat(counts.result()).isEqualTo(new Result("keepsTheBook", "expected: 1L\n but was: 0L"));
        assertThat(asks.result()).isEqualTo(new Result("savesANewTitle", ""));
        assertThat(told.result()).isEqualTo(new Result("refusesATitleItHas", ""));
        assertThat(counts.calls())
                .containsExactly(
                        new Call("existsByTitle(\"Emma\")", "false"),
                        new Call("save(Emma)", "nothing"),
                        new Call("count()", "0"));
        assertThat(asks.calls()).containsExactlyElementsOf(counts.calls().subList(0, 2));
        assertThat(told.calls()).containsExactly(new Call("existsByTitle(\"Emma\")", "true"));

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", List.of(counts, asks, told));
        recording.put("service", Recording.source(BookService.class));
        recording.put("repository", Recording.source(BookRepository.class));
        recording.put("counts", Recording.source(test("counts.BookServiceTest")));
        recording.put("asks", Recording.source(test("asks.BookServiceTest")));
        recording.put("told", Recording.source(test("told.BookServiceTest")));
        recording.put("solutionMember", Recording.source(springlab.testwithafake.buildit.Member.class));
        recording.put("solutionService", Recording.source(springlab.testwithafake.buildit.MemberService.class));
        recording.put("solutionRepository", Recording.source(springlab.testwithafake.buildit.MemberRepository.class));
        recording.put("solutionTest", Recording.source(test("buildit.MemberServiceTest")));
        Recording.save("test-with-a-fake", recording);
    }

    /** With the real repository in the same service, the count is 1. */
    @Test
    void theProgramItselfIsRight() {
        try (var app = Web.start(springlab.testwithafake.library.LibraryApplication.class)) {
            var service = app.getBean(BookService.class);
            assertThat(service.add("Emma")).isTrue();
            assertThat(service.count()).isEqualTo(1);
            assertThat(service.add("Emma")).isFalse();
        }
    }

    /** "In depth": what a mock answers when it was told nothing. */
    @Test
    void anUntoldMockAnswersEmpty() {
        var books = mock(BookRepository.class);
        assertThat(books.existsByTitle("Emma")).isFalse();
        assertThat(books.count()).isZero();
        assertThat(books.findAll()).isEmpty();
        assertThat(books.findById(1L)).isEmpty();
    }

    /** "In depth": the test with a mock passes although the program does not start. */
    @Test
    void aMockDoesNotReadMethodNames() throws Exception {
        assertThat(VisitorTests.run(test("typo.BookServiceTest")))
                .containsExactly(new Result("addsANewTitle", ""));
        assertThatThrownBy(() -> Web.start(springlab.testwithafake.typo.LibraryApplication.class))
                .rootCause()
                .hasMessageContaining("No property 'titel' found");
    }

    /** "Now build it": the test of the solution passes. */
    @Test
    void theSolutionsTestPasses() throws Exception {
        assertThat(VisitorTests.run(test("buildit.MemberServiceTest")))
                .singleElement()
                .satisfies(result -> assertThat(result.failure()).isEmpty());
    }

    /** The visitor's test classes are not public, as JUnit tests usually are not. */
    private static Class<?> test(String name) throws ClassNotFoundException {
        return Class.forName("springlab.testwithafake." + name);
    }

    private static Result only(String version) throws Exception {
        List<Result> results = VisitorTests.run(test(version + ".BookServiceTest"));
        assertThat(results).hasSize(1);
        return results.getFirst();
    }

    /** The same calls as the test makes, on a mock that writes down each answer. */
    private static List<Call> calls(Consumer<BookRepository> tell, Consumer<BookService> use) {
        List<Call> calls = new ArrayList<>();
        BookRepository books = mock(BookRepository.class, withSettings().invocationListeners(report -> {
            var invocation = (org.mockito.invocation.InvocationOnMock) report.getInvocation();
            String method = invocation.getMethod().getName();
            String argument = switch (method) {
                case "existsByTitle" -> "\"" + invocation.getArgument(0) + "\"";
                case "save" -> "Emma";
                default -> "";
            };
            Object answer = report.getReturnedValue();
            calls.add(new Call(method + "(" + argument + ")", answer == null ? "nothing" : answer.toString()));
        }));
        tell.accept(books);
        calls.clear();
        use.accept(new BookService(books));
        return calls;
    }
}
