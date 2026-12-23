package springlab.loadonlywhatyoushow;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import springlab.Recording;
import springlab.relations.Database;
import springlab.relations.SqlLog;

/** Lists three titles in three ways, and records what the database sent for each. */
class LoadOnlyWhatYouShowTest {

    /** A column the database sent, and how many characters it sent in it, over all rows. */
    record Column(String name, int characters) {}

    record Run(List<String> titles, String sql, List<Column> columns) {}

    static final String V1 = "loadonlywhatyoushow/v1";

    @Test
    void recordsThreeWaysToListTitles() throws Exception {
        Run entities = run(springlab.loadonlywhatyoushow.whole.WholeApp.class,
                springlab.loadonlywhatyoushow.whole.FromEntities.class);
        Run lazyBody = run(springlab.loadonlywhatyoushow.lazybody.LazyBodyApp.class,
                springlab.loadonlywhatyoushow.lazybody.FromEntities.class);
        Run records = run(springlab.loadonlywhatyoushow.whole.WholeApp.class,
                springlab.loadonlywhatyoushow.whole.FromRecords.class);

        List<String> titles = List.of("Coffee at home", "Grinding by hand", "Water matters");
        assertThat(List.of(entities, lazyBody, records))
                .allSatisfy(run -> assertThat(run.titles()).isEqualTo(titles));
        assertThat(entities.columns()).contains(new Column("body", 30_000));
        // The lazy mark changed nothing.
        assertThat(lazyBody.sql()).isEqualTo(entities.sql());
        assertThat(lazyBody.columns()).isEqualTo(entities.columns());
        assertThat(records.columns()).extracting(Column::name).containsExactly("id", "title");

        Map<String, Object> runs = new LinkedHashMap<>();
        runs.put("entities", entities);
        runs.put("lazyBody", lazyBody);
        runs.put("records", records);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("article",
                Recording.source(springlab.loadonlywhatyoushow.whole.Article.class));
        recording.put("lazyArticle",
                Recording.source(springlab.loadonlywhatyoushow.lazybody.Article.class));
        recording.put("articleTitle",
                Recording.source(springlab.loadonlywhatyoushow.whole.ArticleTitle.class));
        recording.put("repository",
                Recording.source(springlab.loadonlywhatyoushow.whole.ArticleRepository.class));
        recording.put("fromEntities",
                Recording.source(springlab.loadonlywhatyoushow.whole.FromEntities.class));
        recording.put("fromRecords",
                Recording.source(springlab.loadonlywhatyoushow.whole.FromRecords.class));
        recording.put("migration", Files.readString(Path.of(
                        "src/main/resources/db/loadonlywhatyoushow/buildit/V1__create_book.sql"))
                .strip());
        recording.put("book",
                Recording.source(springlab.loadonlywhatyoushow.buildit.Book.class));
        recording.put("bookTitle",
                Recording.source(springlab.loadonlywhatyoushow.buildit.BookTitle.class));
        recording.put("bookRepository",
                Recording.source(springlab.loadonlywhatyoushow.buildit.BookRepository.class));
        recording.put("bookController",
                Recording.source(springlab.loadonlywhatyoushow.buildit.BookController.class));
        Recording.save("load-only-what-you-show", recording);
    }

    private static Run run(Class<?> application, Class<? extends TitleList> list) {
        Database database = Database.empty();
        try (var app = new SpringApplicationBuilder(application, list)
                .web(WebApplicationType.NONE)
                .run(database.settings(V1))) {
            SqlLog.clear();
            List<String> titles = app.getBean(list).titles();
            assertThat(SqlLog.statements()).hasSize(1);
            String sql = SqlLog.statements().getFirst();
            return new Run(titles, sql, sent(database, sql));
        }
    }

    /** Sends the statement again and measures what comes back. */
    private static List<Column> sent(Database database, String sql) {
        return database.sql().sql(sql).query(rows -> {
            var meta = rows.getMetaData();
            int[] characters = new int[meta.getColumnCount()];
            while (rows.next()) {
                for (int i = 0; i < characters.length; i++) {
                    characters[i] += rows.getString(i + 1).length();
                }
            }
            List<Column> columns = new ArrayList<>();
            for (int i = 0; i < characters.length; i++) {
                columns.add(new Column(meta.getColumnLabel(i + 1), characters[i]));
            }
            return columns;
        });
    }
}
