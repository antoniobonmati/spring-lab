package springlab.changeitdeleteit;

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
import org.springframework.context.ConfigurableApplicationContext;
import springlab.Recording;
import springlab.Web;
import springlab.changeitdeleteit.buildit.MembersApplication;
import tools.jackson.databind.json.JsonMapper;

/** Renames a book in two ways, then deletes one that is not there and one that is. */
@ExtendWith(OutputCaptureExtension.class)
class ChangeItDeleteItTest {

    record Row(long id, String title) {}

    /** One request, its status, and the table once it was answered. */
    record Step(String request, int status, List<Row> rows) {}

    record Run(String saves, List<Step> steps) {}

    private static final String EMMA = "{\"title\":\"Emma\"}";
    private static final String SENT = "{\"title\":\"Emma, revised\"}";

    @Test
    void recordsWhatEachMethodLeavesInTheTable(CapturedOutput output) throws Exception {
        Run fresh = run("new", springlab.changeitdeleteit.fresh.LibraryApplication.class);
        Run found = run("found", springlab.changeitdeleteit.found.LibraryApplication.class);

        Row emma = new Row(1, "Emma");
        Row revised = new Row(2, "Emma, revised");
        assertThat(fresh.steps())
                .containsExactly(
                        new Step("PUT /books/1", 200, List.of(emma, revised)),
                        new Step("DELETE /books/99", 204, List.of(emma, revised)),
                        new Step("DELETE /books/1", 204, List.of(revised)));
        Row renamed = new Row(1, "Emma, revised");
        assertThat(found.steps())
                .containsExactly(
                        new Step("PUT /books/1", 200, List.of(renamed)),
                        new Step("DELETE /books/99", 204, List.of(renamed)),
                        new Step("DELETE /books/1", 204, List.of()));

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("sent", SENT);
        recording.put("before", List.of(emma));
        recording.put("runs", List.of(fresh, found));
        recording.put("update", statement(output, "update "));
        recording.put("delete", statement(output, "delete "));
        recording.put("new", Recording.source(springlab.changeitdeleteit.fresh.BookController.class));
        recording.put("found", Recording.source(springlab.changeitdeleteit.found.BookController.class));
        recording.put("book", Recording.source(springlab.changeitdeleteit.found.Book.class));
        recording.put("solution", Recording.source(springlab.changeitdeleteit.buildit.MemberController.class));
        Recording.save("change-it-delete-it", recording);
    }

    /** The page's 404: only the method that looks for the book first notices that there is none. */
    @Test
    void onlyTheMethodThatLooksFirstKnowsThereIsNoBook() throws Exception {
        try (var app = Web.start(springlab.changeitdeleteit.found.LibraryApplication.class)) {
            assertThat(put(app, "/books/99", SENT)).isEqualTo(404);
            assertThat(Web.get(app, "/books")).isEqualTo("[]");
        }
    }

    /** "Now build it": rename and delete, each with its 404. */
    @Test
    void theSolutionRenamesAndDeletesMembers() throws Exception {
        try (var app = Web.start(MembersApplication.class)) {
            Web.post(app, "/members", "application/json", "{\"name\":\"Ana\"}");

            assertThat(put(app, "/members/1", "{\"name\":\"Anna\"}")).isEqualTo(200);
            assertThat(Web.get(app, "/members")).isEqualTo("[{\"name\":\"Anna\",\"id\":1}]");
            assertThat(put(app, "/members/9", "{\"name\":\"Bo\"}")).isEqualTo(404);

            assertThat(Web.send(app, "DELETE", "/members/1").statusCode()).isEqualTo(204);
            assertThat(Web.send(app, "DELETE", "/members/1").statusCode()).isEqualTo(404);
            assertThat(Web.get(app, "/members")).isEqualTo("[]");
        }
    }

    private static Run run(String saves, Class<?> application) throws Exception {
        try (var app = Web.start(List.of("--spring.jpa.show-sql=true"), application)) {
            Web.post(app, "/books", "application/json", EMMA);
            List<Step> steps = new ArrayList<>();
            int changed = put(app, "/books/1", SENT);
            steps.add(new Step("PUT /books/1", changed, rows(app)));
            for (String path : List.of("/books/99", "/books/1")) {
                int status = Web.send(app, "DELETE", path).statusCode();
                steps.add(new Step("DELETE " + path, status, rows(app)));
            }
            return new Run(saves, steps);
        }
    }

    private static int put(ConfigurableApplicationContext app, String path, String body) throws Exception {
        return Web.put(app, path, "application/json", body).statusCode();
    }

    private static List<Row> rows(ConfigurableApplicationContext app) throws Exception {
        return JsonMapper.shared().readTree(Web.get(app, "/books")).valueStream()
                .map(book -> new Row(book.get("id").asLong(), book.get("title").asString()))
                .toList();
    }

    private static String statement(CapturedOutput output, String start) {
        return output.getOut()
                .lines()
                .filter(line -> line.startsWith("Hibernate: " + start))
                .findFirst()
                .orElseThrow()
                .substring("Hibernate: ".length());
    }
}
