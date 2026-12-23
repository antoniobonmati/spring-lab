package springlab.wheredoesitbegin;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import springlab.transactions.Database;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    static class Probe {

        private final PlatformTransactionManager transactions;

        Probe(PlatformTransactionManager transactions) {
            this.transactions = transactions;
        }

        @Transactional
        boolean packageVisible() {
            return TransactionSynchronizationManager.isActualTransactionActive();
        }

        public boolean callsItsOwnPrivateMethod() {
            return secret();
        }

        @Transactional
        private boolean secret() {
            return TransactionSynchronizationManager.isActualTransactionActive();
        }

        public boolean opensItsOwn() {
            return new TransactionTemplate(transactions)
                    .execute(status -> TransactionSynchronizationManager.isActualTransactionActive());
        }
    }

    @Test
    void whatOthersGetIsAProxyAroundYourObject() {
        try (var app = start()) {
            assertThat(AopUtils.isCglibProxy(app.getBean(Probe.class))).isTrue();
        }
    }

    @Test
    void aPackageVisibleMethodCalledFromOutsideStartsATransaction() {
        try (var app = start()) {
            assertThat(app.getBean(Probe.class).packageVisible()).isTrue();
        }
    }

    @Test
    void aTransactionalPrivateMethodDoesNothing() {
        try (var app = start()) {
            assertThat(app.getBean(Probe.class).callsItsOwnPrivateMethod()).isFalse();
        }
    }

    @Test
    void transactionTemplateStartsOneWithoutAProxy() {
        try (var app = start()) {
            assertThat(app.getBean(Probe.class).opensItsOwn()).isTrue();
        }
    }

    private static ConfigurableApplicationContext start() {
        return new SpringApplicationBuilder(SchoolApp.class, Probe.class)
                .web(WebApplicationType.NONE)
                .run(Database.empty().settings(WhereDoesItBeginTest.V1));
    }
}
