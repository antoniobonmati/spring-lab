package springlab.loadonlywhatyoushow;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import springlab.loadonlywhatyoushow.whole.ArticleRepository;
import springlab.loadonlywhatyoushow.whole.WholeApp;
import springlab.relations.Database;
import springlab.relations.SqlLog;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    @Test
    void anArticleFetchedByIdBringsItsBody() {
        try (var app = new SpringApplicationBuilder(WholeApp.class)
                .run(Database.empty().settings(LoadOnlyWhatYouShowTest.V1))) {
            SqlLog.clear();
            app.getBean(ArticleRepository.class).findById(1L);

            assertThat(SqlLog.statements()).singleElement().asString().contains(".body");
        }
    }
}
