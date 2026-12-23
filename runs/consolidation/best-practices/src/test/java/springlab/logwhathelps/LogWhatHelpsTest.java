package springlab.logwhathelps;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import springlab.Recording;

/** One payment fails. What did each controller leave in the log? */
@ExtendWith(OutputCaptureExtension.class)
class LogWhatHelpsTest {

    /** The log, and which of the three things somebody needs can be read in it. */
    record Run(int status, List<String> log, boolean order, boolean reason, boolean place) {}

    /** No date, thread or process id, which are different in every run. */
    private static final String PATTERN = "%-5level %logger{0} : %msg%n";

    @Test
    void recordsWhatCanBeFound(CapturedOutput output) throws Exception {
        Run messageOnly = run(MessageOnly.class, output);
        Run orderAndException = run(OrderAndException.class, output);
        Run catchesNothing = run(CatchesNothing.class, output);

        assertThat(messageOnly.status()).isEqualTo(502);
        assertThat(messageOnly.log()).containsExactly(
                "ERROR MessageOnly : Payment failed: Payment not accepted");
        assertThat(facts(messageOnly)).containsExactly(false, false, false);
        assertThat(orderAndException.status()).isEqualTo(502);
        assertThat(orderAndException.log()).first()
                .isEqualTo("ERROR OrderAndException : Payment of order 7 failed");
        assertThat(facts(orderAndException)).containsExactly(true, true, true);
        assertThat(catchesNothing.status()).isEqualTo(500);
        assertThat(facts(catchesNothing)).containsExactly(false, true, true);

        Map<String, Object> runs = new LinkedHashMap<>();
        runs.put("messageOnly", messageOnly);
        runs.put("orderAndException", orderAndException);
        runs.put("catchesNothing", catchesNothing);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("messageOnly", Recording.source(MessageOnly.class));
        recording.put("orderAndException", Recording.source(OrderAndException.class));
        recording.put("catchesNothing", Recording.source(CatchesNothing.class));
        recording.put("checkout", Recording.source(Checkout.class));
        recording.put("bank", Recording.source(Bank.class));
        recording.put("bookController",
                Recording.source(springlab.logwhathelps.buildit.BookController.class));
        Recording.save("log-what-helps", recording);
    }

    private static List<Boolean> facts(Run run) {
        return List.of(run.order(), run.reason(), run.place());
    }

    private static Run run(Class<?> controller, CapturedOutput output) throws Exception {
        try (var app = Shop.start(List.of(ShopApp.class, controller),
                "logging.level.root=warn", "logging.pattern.console=" + PATTERN)) {
            int before = output.getOut().length();
            int status = Shop.post(app, "/orders/7/pay");
            List<String> log = shortened(output.getOut().substring(before));
            String all = String.join("\n", log);
            return new Run(status, log, all.contains("order 7"), all.contains("card expired"),
                    all.contains("Bank.java:"));
        }
    }

    /** Every line, except that the stack frames of libraries become one "…". */
    private static List<String> shortened(String output) {
        List<String> lines = new ArrayList<>();
        for (String line : output.split("\\R")) {
            boolean libraryFrame = line.startsWith("\tat ") && !line.contains("springlab.logwhathelps.")
                    || line.startsWith("\t... ");
            String kept = libraryFrame ? "    …"
                    // Without "~[classes/:na]", which says where the class was loaded from.
                    : line.replaceFirst(" ~?\\[classes/:na]$", "")
                            .replace("\t", "    ")
                            .replace("springlab.logwhathelps.", "");
            if (!kept.isBlank() && !(libraryFrame && lines.getLast().equals(kept))) {
                lines.add(kept);
            }
        }
        return lines;
    }
}
