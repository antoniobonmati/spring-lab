package springlab.arealdatabaseinatest;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.datasource.DelegatingDataSource;

/** Writes down what the database answered to each statement the application sent it. */
@TestConfiguration
class Trace {

    /** "added", "skipped", "duplicate", "refused" or "unreadable". */
    static final List<String> ANSWERS = new ArrayList<>();

    @Bean
    static BeanPostProcessor tracedDataSource() {
        return new BeanPostProcessor() {
            @Override
            public Object postProcessAfterInitialization(Object bean, String name) {
                if (!(bean instanceof DataSource dataSource)) {
                    return bean;
                }
                return new DelegatingDataSource(dataSource) {
                    @Override
                    public Connection getConnection() throws SQLException {
                        return watch(Connection.class, super.getConnection());
                    }
                };
            }
        };
    }

    private static <T> T watch(Class<T> type, T target) {
        InvocationHandler handler = (proxy, method, args) -> {
            Object result = call(target, method, args);
            if (method.getName().equals("prepareStatement")) {
                return watch(PreparedStatement.class, (PreparedStatement) result);
            }
            if (method.getName().equals("executeUpdate")) {
                ANSWERS.add((int) result == 1 ? "added" : "skipped");
            }
            return result;
        };
        return type.cast(Proxy.newProxyInstance(
                Trace.class.getClassLoader(), new Class<?>[] {type}, handler));
    }

    private static Object call(Object target, Method method, Object[] args) throws Throwable {
        try {
            return method.invoke(target, args);
        } catch (InvocationTargetException failed) {
            if (failed.getCause() instanceof SQLException refused
                    && (method.getName().startsWith("prepare")
                            || method.getName().startsWith("execute"))) {
                ANSWERS.add(switch (refused.getSQLState()) {
                    case "23505" -> "duplicate";
                    case "25P02" -> "refused";
                    default -> "unreadable";
                });
            }
            throw failed.getCause();
        }
    }
}
