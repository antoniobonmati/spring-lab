package springlab.whatrollsback;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.UnexpectedRollbackException;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.annotation.RollbackOn;
import org.springframework.transaction.annotation.Transactional;
import springlab.transactions.Database;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    @EnableTransactionManagement(rollbackOn = RollbackOn.ALL_EXCEPTIONS)
    static class RollBackForAll {}

    static class Orders {

        private final JdbcClient database;

        Orders(JdbcClient database) {
            this.database = database;
        }

        @Transactional
        public void failsWithAnError() {
            save();
            throw new AssertionError("boom");
        }

        @Transactional(noRollbackFor = IllegalStateException.class)
        public void keepsItsOrder() {
            save();
            throw new IllegalStateException("boom");
        }

        @Transactional
        public void fails() {
            save();
            throw new IllegalStateException("boom");
        }

        void save() {
            database.sql("insert into orders (product) values ('Mug')").update();
        }
    }

    static class Caller {

        private final Orders orders;

        Caller(Orders orders) {
            this.orders = orders;
        }

        @Transactional
        public void catchesWhatTheOtherThrew() {
            try {
                orders.fails();
            } catch (IllegalStateException caught) {
                // The failure seems to be dealt with.
            }
        }
    }

    @Test
    void oneSettingMakesCheckedExceptionsRollBackToo() {
        Database database = Database.empty();
        try (var app = start(database, ShopApp.class, ThrowsChecked.class, RollBackForAll.class)) {
            assertThatThrownBy(() -> app.getBean(ThrowsChecked.class).order("Mug"))
                    .isInstanceOf(OutOfStockException.class);

            assertThat(WhatRollsBackTest.orders(database)).isEmpty();
        }
    }

    @Test
    void anErrorRollsBack() {
        Database database = Database.empty();
        try (var app = start(database, ShopApp.class, Orders.class)) {
            assertThatThrownBy(() -> app.getBean(Orders.class).failsWithAnError())
                    .isInstanceOf(AssertionError.class);

            assertThat(WhatRollsBackTest.orders(database)).isEmpty();
        }
    }

    @Test
    void noRollbackForKeepsTheChangesOfAnUncheckedException() {
        Database database = Database.empty();
        try (var app = start(database, ShopApp.class, Orders.class)) {
            assertThatThrownBy(() -> app.getBean(Orders.class).keepsItsOrder())
                    .isInstanceOf(IllegalStateException.class);

            assertThat(WhatRollsBackTest.orders(database)).containsExactly("Mug");
        }
    }

    @Test
    void aFailureCaughtOutsideAnotherTransactionalMethodStillRollsBack() {
        Database database = Database.empty();
        try (var app = start(database, ShopApp.class, Orders.class, Caller.class)) {
            assertThatThrownBy(() -> app.getBean(Caller.class).catchesWhatTheOtherThrew())
                    .isInstanceOf(UnexpectedRollbackException.class);

            assertThat(WhatRollsBackTest.orders(database)).isEmpty();
        }
    }

    private static ConfigurableApplicationContext start(Database database, Class<?>... sources) {
        return new SpringApplicationBuilder(sources)
                .web(WebApplicationType.NONE)
                .run(database.settings(WhatRollsBackTest.V1));
    }
}
