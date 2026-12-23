package springlab.transactions;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** A new, empty database in a real PostgreSQL, which runs in a container for this topic's tests. */
public final class Database {

    private static final PostgreSQLContainer SERVER = new PostgreSQLContainer("postgres:17.12-alpine");
    private static final AtomicInteger DATABASES = new AtomicInteger();

    static {
        SERVER.start();
    }

    private final String url;

    private Database(String url) {
        this.url = url;
    }

    public static Database empty() {
        String name = "run" + DATABASES.incrementAndGet();
        new Database(SERVER.getJdbcUrl()).sql().sql("create database " + name).update();
        return new Database(SERVER.getJdbcUrl()
                .replace("/" + SERVER.getDatabaseName(), "/" + name));
    }

    /**
     * What an application needs to use this database: the tables come from the migrations of one
     * folder under db/, and the SQL that Hibernate runs is written to the log of this topic.
     */
    public String[] settings(String folder, String... more) {
        List<String> settings = new ArrayList<>(List.of(
                // Port 0 on this address only, so the port is never one another program holds there.
                "--server.address=127.0.0.1",
                "--server.port=0",
                "--spring.datasource.url=" + url,
                "--spring.datasource.username=" + SERVER.getUsername(),
                "--spring.datasource.password=" + SERVER.getPassword(),
                "--spring.flyway.locations=classpath:db/" + folder,
                "--spring.jpa.properties.hibernate.session_factory.statement_inspector="
                        + SqlLog.class.getName()));
        settings.addAll(List.of(more));
        return settings.toArray(String[]::new);
    }

    public JdbcClient sql() {
        return JdbcClient.create(
                new DriverManagerDataSource(url, SERVER.getUsername(), SERVER.getPassword()));
    }
}
