package springlab.onepageatatime;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.web.PagedModel;
import springlab.testing.Database;
import springlab.testing.SqlLog;
import tools.jackson.databind.json.JsonMapper;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Test
    void aClientGetsAtMostTwoThousandRows() throws Exception {
        assertThat(rowsForAMillion()).isEqualTo(2000);
    }

    @Test
    void aPropertyLowersThatLimit() throws Exception {
        assertThat(rowsForAMillion("--spring.data.web.pageable.max-page-size=50")).isEqualTo(50);
    }

    private static int rowsForAMillion(String... settings) throws Exception {
        Database database = Database.empty();
        try (var app = start(database, settings);
                var http = HttpClient.newHttpClient()) {
            database.sql()
                    .sql("insert into post (title) select 'More' from generate_series(1, 2500)")
                    .update();
            var response = http.send(
                    HttpRequest.newBuilder(URI.create("http://127.0.0.1:"
                                    + app.getEnvironment().getProperty("local.server.port")
                                    + "/posts?size=1000000"))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            return JSON.readTree(response.body()).size();
        }
    }

    @Test
    void withoutASortTheDatabaseChoosesTheOrder() {
        Database database = Database.empty();
        try (var app = start(database)) {
            var posts = app.getBean(PostRepository.class);
            Post second = posts.findById(2L).orElseThrow();
            second.setTitle("Edited");
            posts.save(second);
            SqlLog.clear();

            var page = posts.findAllBy(PageRequest.of(0, 6));

            assertThat(SqlLog.statements()).singleElement().asString().doesNotContain("order by");
            // PostgreSQL wrote the edited row anew, and finds it last.
            assertThat(page).extracting(Post::getId).containsExactly(1L, 3L, 4L, 5L, 6L, 2L);
        }
    }

    @Test
    void aPageCountsEveryRowWithASecondQuery() {
        try (var app = start(Database.empty())) {
            var posts = app.getBean(PostRepository.class);
            SqlLog.clear();
            posts.findAllBy(PageRequest.of(0, 3));
            assertThat(SqlLog.statements()).hasSize(1);
            SqlLog.clear();

            var page = posts.findAll(PageRequest.of(0, 3));

            assertThat(SqlLog.statements()).hasSize(2).last().asString().contains("count(");
            String json =
                    app.getBean(JsonMapper.class).writeValueAsString(new PagedModel<>(page));
            assertThat(JSON.readTree(json).propertyNames())
                    .containsExactly("content", "page");
            assertThat(JSON.readTree(json).get("page").get("totalElements").asLong())
                    .isEqualTo(6);
        }
    }

    private static ConfigurableApplicationContext start(Database database, String... settings) {
        return new SpringApplicationBuilder(PostApp.class, ByPageNumber.class)
                .run(database.settings(OnePageAtATimeTest.V1, settings));
    }
}
