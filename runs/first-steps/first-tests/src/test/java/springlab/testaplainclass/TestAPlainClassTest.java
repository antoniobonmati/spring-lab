package springlab.testaplainclass;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import springlab.Recording;
import springlab.VisitorTests;
import springlab.VisitorTests.Result;

/** Runs two tests and then three against the code with >= and with >. */
class TestAPlainClassTest {

    record Run(String code, int tests, List<Result> results) {}

    private static final Result FEW = new Result("aFewDaysIsNotLate", "");
    private static final Result MANY = new Result("manyDaysIsLate", "");

    @Test
    void recordsWhatTheTestsSayAboutEachLoan() throws Exception {
        Run inclusiveTwo = run(">=", test("inclusive.two.LoanTest"));
        Run inclusiveThree = run(">=", test("inclusive.three.LoanTest"));
        Run exclusiveTwo = run(">", test("exclusive.two.LoanTest"));
        Run exclusiveThree = run(">", test("exclusive.three.LoanTest"));

        assertThat(inclusiveTwo.results()).containsExactly(FEW, MANY);
        assertThat(exclusiveTwo.results()).containsExactly(FEW, MANY);
        assertThat(inclusiveThree.results())
                .containsExactly(
                        FEW,
                        new Result("theFourteenthDayIsNotLate", "Expecting value to be false but was true"),
                        MANY);
        assertThat(exclusiveThree.results())
                .containsExactly(FEW, new Result("theFourteenthDayIsNotLate", ""), MANY);
        List<Integer> inclusive = lateDays(new springlab.testaplainclass.inclusive.Loan()::isLate);
        List<Integer> exclusive = lateDays(new springlab.testaplainclass.exclusive.Loan()::isLate);
        assertThat(inclusive).startsWith(14, 15);
        assertThat(exclusive).startsWith(15, 16);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        Map<String, List<Integer>> late = new LinkedHashMap<>();
        late.put(">=", inclusive);
        late.put(">", exclusive);
        recording.put("late", late);
        recording.put("runs", List.of(inclusiveTwo, inclusiveThree, exclusiveTwo, exclusiveThree));
        recording.put("inclusive", Recording.source(springlab.testaplainclass.inclusive.Loan.class));
        recording.put("exclusive", Recording.source(springlab.testaplainclass.exclusive.Loan.class));
        recording.put("two", Recording.source(test("inclusive.two.LoanTest")));
        recording.put("three", Recording.source(test("inclusive.three.LoanTest")));
        recording.put("solution", Recording.source(springlab.testaplainclass.buildit.Renewal.class));
        recording.put("solutionTest", Recording.source(
                test("buildit.RenewalTest")));
        Recording.save("test-a-plain-class", recording);
    }

    /** "Now build it": three tests, one on each side of the line and one further away. */
    @Test
    void theSolutionsTestsPass() throws Exception {
        assertThat(VisitorTests.run(test("buildit.RenewalTest")))
                .hasSize(3)
                .allSatisfy(result -> assertThat(result.failure()).isEmpty());
    }

    /** The visitor's test classes are not public, as JUnit tests usually are not. */
    private static Class<?> test(String name) throws ClassNotFoundException {
        return Class.forName("springlab.testaplainclass." + name);
    }

    private static Run run(String code, Class<?> tests) throws Exception {
        List<Result> results = VisitorTests.run(tests);
        return new Run(code, results.size(), results);
    }

    private static List<Integer> lateDays(IntPredicate isLate) {
        return IntStream.rangeClosed(1, 20).filter(isLate).boxed().toList();
    }
}
