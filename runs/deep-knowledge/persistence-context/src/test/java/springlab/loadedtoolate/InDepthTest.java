package springlab.loadedtoolate;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Field;
import java.util.function.Consumer;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionTemplate;
import springlab.loadedtoolate.shop.Customer;
import springlab.loadedtoolate.shop.CustomerRepository;
import springlab.loadedtoolate.shop.PurchaseOrderRepository;
import springlab.testing.Database;
import springlab.testing.SqlLog;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    /** Runs with the stand-in for the order's customer, inside one transaction. */
    private static void withOwner(Consumer<Owner> work) {
        try (var app = LoadedTooLateTest.shop(Database.empty())) {
            app.getBean(TransactionTemplate.class).executeWithoutResult(status -> {
                Customer owner = app.getBean(PurchaseOrderRepository.class).findById(1L).orElseThrow().getCustomer();
                SqlLog.clear();
                work.accept(new Owner(owner, app.getBean(CustomerRepository.class)));
            });
        }
    }

    private record Owner(Customer standIn, CustomerRepository customers) {}

    private static Object emailField(Customer customer) {
        try {
            Field email = Customer.class.getDeclaredField("email");
            email.setAccessible(true);
            return email.get(customer);
        } catch (ReflectiveOperationException failure) {
            throw new AssertionError(failure);
        }
    }

    @Test
    void itsOwnFieldsStayEmptyEvenOnceLoaded() {
        withOwner(owner -> {
            assertThat(owner.standIn().getEmail()).isEqualTo("ana@example.com");
            assertThat(Hibernate.isInitialized(owner.standIn())).isTrue();
            assertThat(emailField(owner.standIn())).isNull();
            assertThat(emailField((Customer) Hibernate.unproxy(owner.standIn()))).isEqualTo("ana@example.com");
        });
    }

    @Test
    void theIdIsKnownWithoutLoading() {
        withOwner(owner -> {
            assertThat(owner.standIn().getId()).isEqualTo(1);
            assertThat(Hibernate.isInitialized(owner.standIn())).isFalse();
            assertThat(SqlLog.statements()).isEmpty();
        });
    }

    @Test
    void hibernateTellsItsRealClass() {
        withOwner(owner -> {
            assertThat(owner.standIn().getClass()).isNotEqualTo(Customer.class);
            assertThat(owner.standIn()).isInstanceOf(Customer.class);
            assertThat(Hibernate.getClass(owner.standIn())).isEqualTo(Customer.class);
        });
    }

    @Test
    void findByIdGivesTheStandInBack() {
        withOwner(owner -> {
            Customer found = owner.customers().findById(1L).orElseThrow();
            assertThat(found).isSameAs(owner.standIn());
            assertThat(found.getClass()).isNotEqualTo(Customer.class);
        });
    }
}
