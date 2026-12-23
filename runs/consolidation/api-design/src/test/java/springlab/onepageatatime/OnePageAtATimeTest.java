package springlab.onepageatatime;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.builder.SpringApplicationBuilder;
import springlab.Recording;
import springlab.testing.Database;
import springlab.testing.SqlLog;
import tools.jackson.databind.json.JsonMapper;

/** Somebody reads page 1, the list changes, and they read page 2. Records both pages. */
class OnePageAtATimeTest {

    record Item(long id, String title) {}

    /** The two requests, what they gave, the posts at the end and the SQL of the second page. */
    record Run(String first, List<Long> page1, String second, List<Long> page2, List<Long> now,
            String sql) {}

    static final String V1 = "onepageatatime/v1";
    private static final String PUBLISH = "insert into post (title) values ('Post 7')";
    private static final String DELETE = "delete from post where id = 5";
    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Test
    void recordsPageTwoAfterTheListChanged() throws Exception {
        Run publishedByNumber = run(ByPageNumber.class, PUBLISH, "/posts?page=1");
        Run publishedAfter = run(AfterTheLastPost.class, PUBLISH, "/posts?before=4");
        Run deletedByNumber = run(ByPageNumber.class, DELETE, "/posts?page=1");
        Run deletedAfter = run(AfterTheLastPost.class, DELETE, "/posts?before=4");

        for (Run run : List.of(publishedByNumber, publishedAfter, deletedByNumber, deletedAfter)) {
            assertThat(run.page1()).containsExactly(6L, 5L, 4L);
        }
        assertThat(publishedByNumber.page2()).containsExactly(4L, 3L, 2L);
        assertThat(deletedByNumber.page2()).containsExactly(2L, 1L);
        assertThat(publishedAfter.page2()).containsExactly(3L, 2L, 1L);
        assertThat(deletedAfter.page2()).containsExactly(3L, 2L, 1L);
        assertThat(publishedByNumber.sql()).contains("order by", "offset ? rows");
        assertThat(publishedAfter.sql()).contains("where", "id<?").doesNotContain("offset");

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        Map<String, Object> runs = new LinkedHashMap<>();
        runs.put("published", pair(publishedByNumber, publishedAfter));
        runs.put("deleted", pair(deletedByNumber, deletedAfter));
        recording.put("runs", runs);
        recording.put("byNumber", Recording.source(ByPageNumber.class));
        recording.put("after", Recording.source(AfterTheLastPost.class));
        recording.put("repository", Recording.source(PostRepository.class));
        recording.put("migration", java.nio.file.Files.readString(java.nio.file.Path.of(
                        "src/main/resources/db/onepageatatime/buildit/V1__create_book.sql"))
                .strip());
        recording.put("book", Recording.source(springlab.onepageatatime.buildit.Book.class));
        recording.put("bookRepository",
                Recording.source(springlab.onepageatatime.buildit.BookRepository.class));
        recording.put("bookController",
                Recording.source(springlab.onepageatatime.buildit.BookController.class));
        Recording.save("one-page-at-a-time", recording);
    }

    private static Map<String, Run> pair(Run byNumber, Run after) {
        Map<String, Run> pair = new LinkedHashMap<>();
        pair.put("number", byNumber);
        pair.put("after", after);
        return pair;
    }

    private static Run run(Class<?> controller, String change, String second) throws Exception {
        Database database = Database.empty();
        try (var app = new SpringApplicationBuilder(PostApp.class, controller)
                        .run(database.settings(V1));
                var http = HttpClient.newHttpClient()) {
            String root = "http://127.0.0.1:"
                    + app.getEnvironment().getProperty("local.server.port");

            List<Long> page1 = ids(http, root + "/posts");
            database.sql().sql(change).update();
            SqlLog.clear();
            List<Long> page2 = ids(http, root + second);
            assertThat(SqlLog.statements()).hasSize(1);
            List<Long> now = database.sql()
                    .sql("select id from post order by id desc")
                    .query(Long.class)
                    .list();
            return new Run("/posts", page1, second, page2, now, SqlLog.statements().getFirst());
        }
    }

    private static List<Long> ids(HttpClient http, String address) throws Exception {
        var response = http.send(
                HttpRequest.newBuilder(URI.create(address)).build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);
        return Arrays.stream(JSON.readValue(response.body(), Item[].class))
                .map(Item::id)
                .toList();
    }
}
