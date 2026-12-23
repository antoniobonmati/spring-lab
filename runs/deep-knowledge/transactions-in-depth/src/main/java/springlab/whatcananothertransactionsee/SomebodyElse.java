package springlab.whatcananothertransactionsee;

import java.sql.Connection;
import java.sql.SQLException;
import javax.sql.DataSource;

/** Another transaction, on a connection of its own, that commits when it is told to. */
public class SomebodyElse implements AutoCloseable {

    private Connection connection;

    SomebodyElse(DataSource dataSource) {
        run(() -> {
            connection = dataSource.getConnection();
            connection.setAutoCommit(false); // nothing is committed until commits()
        });
    }

    void changesThePrice() {
        run(() -> connection.createStatement().executeUpdate("update product set price = 12 where id = 1"));
    }

    void commits() {
        run(() -> connection.commit());
    }

    @Override
    public void close() {
        run(() -> connection.close()); // and its statements with it
    }

    private interface Jdbc {
        void run() throws SQLException;
    }

    private static void run(Jdbc work) {
        try {
            work.run();
        } catch (SQLException failure) {
            throw new IllegalStateException(failure);
        }
    }
}
