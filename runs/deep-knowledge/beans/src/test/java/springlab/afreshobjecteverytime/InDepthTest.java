package springlab.afreshobjecteverytime;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Lookup;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Scope;
import org.springframework.context.annotation.ScopedProxyMode;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    @Test
    void toStringOnTheProxyMakesADraftButHashCodeDoesNot() {
        try (var app = new AnnotationConfigApplicationContext(
                Journal.class, ProxiedDraft.class, ProxyDesk.class)) {
            Draft proxy = app.getBean("draft", Draft.class);
            Journal journal = app.getBean(Journal.class);
            proxy.hashCode();
            proxy.equals(proxy);
            assertThat(journal.drafts()).isEmpty();
            proxy.toString();
            assertThat(journal.drafts()).hasSize(1);
        }
    }

    static class Basket {
        private int items;

        int fillAndCount() {
            add();
            add();
            return items;
        }

        void add() {
            items++;
        }
    }

    @Configuration
    static class ProxiedBasket {
        @Bean
        @Scope(value = "prototype", proxyMode = ScopedProxyMode.TARGET_CLASS)
        Basket basket() {
            return new Basket();
        }
    }

    @Test
    void callsTheObjectMakesOnItselfStayOnThatObject() {
        try (var app = new AnnotationConfigApplicationContext(ProxiedBasket.class)) {
            Basket proxy = app.getBean("basket", Basket.class);
            assertThat(proxy.fillAndCount()).isEqualTo(2);
        }
    }

    static class Concrete {
        @Lookup
        Draft newDraft() {
            return null;
        }
    }

    @Configuration
    static class MadeByHand {
        @Bean
        Concrete concrete() {
            return new Concrete();
        }
    }

    @Test
    void lookupIsIgnoredOnAnObjectABeanMethodBuilt() {
        try (var app = new AnnotationConfigApplicationContext(
                Journal.class, PrototypeDraft.class, MadeByHand.class)) {
            assertThat(app.getBean(Concrete.class).newDraft()).isNull();
        }
    }

    record Letter(String to) {}

    static class Post {
        @Lookup
        Letter letterTo(String to) {
            return null;
        }
    }

    static class Office {
        final ObjectProvider<Letter> letters;

        Office(ObjectProvider<Letter> letters) {
            this.letters = letters;
        }
    }

    @Configuration
    static class Letters {
        @Bean
        @Scope("prototype")
        Letter letter(String to) {
            return new Letter(to);
        }
    }

    @Test
    void bothCanPassArgumentsToTheNewObject() {
        try (var app = new AnnotationConfigApplicationContext(Letters.class, Post.class, Office.class)) {
            assertThat(app.getBean(Office.class).letters.getObject("Ana").to()).isEqualTo("Ana");
            assertThat(app.getBean(Post.class).letterTo("Bo").to()).isEqualTo("Bo");
        }
    }
}
