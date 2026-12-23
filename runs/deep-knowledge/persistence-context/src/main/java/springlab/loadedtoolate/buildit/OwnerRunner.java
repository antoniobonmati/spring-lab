package springlab.loadedtoolate.buildit;

import jakarta.persistence.EntityManager;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class OwnerRunner implements CommandLineRunner {

    private final EntityManager entities;
    private final TransactionTemplate transaction;
    private final OwnerCheck check;

    OwnerRunner(EntityManager entities, TransactionTemplate transaction, OwnerCheck check) {
        this.entities = entities;
        this.transaction = transaction;
        this.check = check;
    }

    @Override
    public void run(String... args) {
        transaction.executeWithoutResult(status -> {
            Customer ana = new Customer(1L, "ana@example.com");
            entities.persist(ana);
            entities.persist(new PurchaseOrder(1L, ana));
        });
        // What a sign-in would keep, loaded by a transaction of its own.
        Customer ana = transaction.execute(status -> entities.find(Customer.class, 1L));
        String inside = check.bothWays(1, ana);
        // No transaction now. The stand-in knows its id without loading anything.
        boolean after = ana.getId().equals(check.ownerOf(1).getId());
        LoggerFactory.getLogger(OwnerRunner.class).info("inside: {}, after: {}", inside, after);
    }
}
