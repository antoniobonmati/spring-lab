package springlab.whataproxycannottouch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Proves what the lesson's "In depth" says. */
@ExtendWith(OutputCaptureExtension.class)
class InDepthTest {

    static class Counted {
        static int constructed;
        final String name;

        Counted() {
            name = "set";
            constructed++;
        }

        @Transactional
        public boolean work() {
            return active();
        }

        @Transactional
        protected boolean protectedWork() {
            return active();
        }

        @Transactional
        boolean packageWork() {
            return active();
        }

        public boolean callsPrivate() {
            return privateWork();
        }

        @Transactional
        private boolean privateWork() {
            return active();
        }

        private static boolean active() {
            return TransactionSynchronizationManager.isActualTransactionActive();
        }
    }

    @Test
    void theProxyIsNeverConstructedSoItsFieldsStayEmpty() {
        Counted.constructed = 0;
        try (var app = start(Counted.class)) {
            var bean = app.getBean(Counted.class);
            assertThat(Counted.constructed).isEqualTo(1);
            // Reading a field of the bean reads the proxy's own, not your object's.
            assertThat(bean.name).isNull();
        }
    }

    @Test
    void protectedAndPackageMethodsAreAdvisedButPrivateOnesAreNot() {
        try (var app = start(Counted.class)) {
            var bean = app.getBean(Counted.class);
            assertThat(bean.protectedWork()).isTrue();
            assertThat(bean.packageWork()).isTrue();
            assertThat(bean.callsPrivate()).isFalse();
        }
    }

    static final class Sealed {
        @Transactional
        public void work() {}
    }

    @Test
    void aFinalClassCannotBeProxied() {
        assertThatThrownBy(() -> start(Sealed.class)).hasStackTraceContaining("Cannot subclass final class");
    }

    static class Quiet {
        @Transactional
        public void work() {}

        public final void sealed() {}
    }

    @Test
    void springOnlyMentionsAFinalMethodAtDebugLevel(CapturedOutput output) {
        String warning = "cannot get proxied via CGLIB";
        start(Quiet.class, "--logging.level.org.springframework.aop=debug").close();
        assertThat(output.getOut()).containsPattern("DEBUG .*CglibAopProxy.*Quiet.sealed\\(\\)\\] " + warning);
    }

    interface Named {
        String name();
    }

    static class Behind implements Named {
        private final String name = "set";

        @Override
        @Transactional
        public final String name() {
            return name;
        }
    }

    @Test
    void behindAnInterfaceProxyAFinalMethodRunsOnYourObject() {
        try (var app = start(Behind.class, "--spring.aop.proxy-target-class=false")) {
            assertThat(app.getBean(Named.class).name()).isEqualTo("set");
        }
    }

    private static ConfigurableApplicationContext start(Class<?> type, String... arguments) {
        return new SpringApplicationBuilder(App.class).sources(type).run(arguments);
    }
}
