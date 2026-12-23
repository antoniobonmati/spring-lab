package springlab.testing;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.function.Consumer;
import javax.sql.DataSource;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.jdbc.datasource.DelegatingDataSource;

/**
 * Watches the application's JDBC connections, below Hibernate and Spring: every execute,
 * executeBatch, commit and rollback, and whether the connection was in auto-commit then.
 * Register it as a bean of the application.
 */
public class JdbcWatch implements BeanPostProcessor {

    /** The kind is "execute", "batch", "commit" or "rollback"; rows is what a batch carried. */
    public record Call(String kind, String sql, int rows, boolean autoCommit) {}

    private final Consumer<Call> seen;

    public JdbcWatch(Consumer<Call> seen) {
        this.seen = seen;
    }

    @Override
    public Object postProcessAfterInitialization(Object bean, String name) {
        if (!(bean instanceof DataSource dataSource)) return bean;
        return new DelegatingDataSource(dataSource) {
            @Override
            public Connection getConnection() throws SQLException {
                return watch(super.getConnection());
            }
        };
    }

    private Connection watch(Connection connection) {
        return proxy(Connection.class, connection, (method, args, result) -> {
            if (method.equals("commit") || method.equals("rollback")) {
                seen.accept(new Call(method, "", 0, false));
            }
            return method.equals("prepareStatement")
                    ? watch(connection, (PreparedStatement) result, (String) args[0])
                    : result;
        });
    }

    private PreparedStatement watch(Connection connection, PreparedStatement statement, String sql) {
        int[] batched = {0};
        return proxy(PreparedStatement.class, statement, (method, args, result) -> {
            switch (method) {
                case "addBatch" -> batched[0]++;
                case "executeBatch" -> {
                    seen.accept(new Call("batch", sql, batched[0], connection.getAutoCommit()));
                    batched[0] = 0;
                }
                case "execute", "executeQuery", "executeUpdate" ->
                        seen.accept(new Call("execute", sql, 1, connection.getAutoCommit()));
                default -> {}
            }
            return result;
        });
    }

    /** What to do after a call has gone through to the real object. */
    private interface After {
        Object call(String method, Object[] args, Object result) throws SQLException;
    }

    private static <T> T proxy(Class<T> type, T target, After after) {
        InvocationHandler handler = (Object proxy, Method method, Object[] args) -> {
            Object result;
            try {
                result = method.invoke(target, args);
            } catch (InvocationTargetException failure) {
                throw failure.getCause();
            }
            return after.call(method.getName(), args, result);
        };
        return type.cast(Proxy.newProxyInstance(JdbcWatch.class.getClassLoader(), new Class<?>[] {type}, handler));
    }
}
