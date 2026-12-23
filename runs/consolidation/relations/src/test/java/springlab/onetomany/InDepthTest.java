package springlab.onetomany;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import springlab.relations.Database;
import springlab.relations.SqlLog;

/** Proves what the lesson's "In depth" says. */
@ExtendWith(OutputCaptureExtension.class)
class InDepthTest {

    @Test
    void openInViewIsOnUnlessYouTurnItOffAndBootWarns(CapturedOutput output) {
        start().close();

        assertThat(output).contains("spring.jpa.open-in-view is enabled by default");
    }

    @Test
    void aManyToOneIsEagerAndAOneToManyIsLazyUnlessYouSayOtherwise() throws Exception {
        assertThat(ManyToOne.class.getMethod("fetch").getDefaultValue())
                .hasToString("EAGER");
        assertThat(OneToMany.class.getMethod("fetch").getDefaultValue())
                .hasToString("LAZY");
    }

    @Test
    void whatWasReadInsideTheTransactionCanStillBeReadAfterIt() {
        try (var app = start()) {
            var orders = app.getBean(OrderService.class);
            var transaction = new TransactionTemplate(app.getBean(PlatformTransactionManager.class));
            Order order = transaction.execute(status -> {
                Order found = orders.find(1);
                found.getLines().size();
                return found;
            });
            SqlLog.clear();

            assertThat(order.getLines()).hasSize(3);
            assertThat(SqlLog.statements()).isEmpty();
        }
    }

    private static ConfigurableApplicationContext start() {
        return new SpringApplicationBuilder(OrderApp.class, OrderService.class)
                .run(Database.empty().settings(OneToManyTest.V1));
    }
}
