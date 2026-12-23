package springlab.testing;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.springframework.transaction.TransactionExecution;
import org.springframework.transaction.TransactionExecutionListener;

/**
 * What one run really did, in order: every SQL statement Hibernate sent and, when this is also a
 * bean of the application, where each transaction began, was told to commit and ended.
 */
public class SqlLog implements StatementInspector, TransactionExecutionListener {

    /**
     * One moment of a run. The kind is "sql", "begin", "committing", "commit" or "rollback", or
     * one a test adds. Between "committing" and "commit" is what the commit itself sends.
     */
    public record Event(String kind, String text) {}

    private static final List<Event> EVENTS = new CopyOnWriteArrayList<>();

    public static void clear() {
        EVENTS.clear();
    }

    public static void add(String kind, String text) {
        EVENTS.add(new Event(kind, text));
    }

    public static List<Event> events() {
        return new ArrayList<>(EVENTS);
    }

    public static List<String> statements() {
        return EVENTS.stream().filter(e -> e.kind().equals("sql")).map(Event::text).toList();
    }

    @Override
    public String inspect(String sql) {
        add("sql", sql);
        return sql;
    }

    @Override
    public void afterBegin(TransactionExecution transaction, Throwable failure) {
        add("begin", name(transaction));
    }

    @Override
    public void beforeCommit(TransactionExecution transaction) {
        add("committing", name(transaction));
    }

    @Override
    public void afterCommit(TransactionExecution transaction, Throwable failure) {
        add("commit", name(transaction));
    }

    @Override
    public void afterRollback(TransactionExecution transaction, Throwable failure) {
        add("rollback", name(transaction));
    }

    /**
     * The class and method the transaction is named after, without its package. A transaction
     * started by hand has no name.
     */
    private static String name(TransactionExecution transaction) {
        return transaction.getTransactionName().replaceFirst(".*\\.(?=\\w+\\.\\w+$)", "");
    }
}
