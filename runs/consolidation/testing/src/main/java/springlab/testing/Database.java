package springlab.testing;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import javax.sql.DataSource;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** A new, empty database in a real PostgreSQL, which runs in a container while a topic's tests do. */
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

    /** What an application needs to use this database, with migrations from folders under db/. */
    public String[] connection(String... folders) {
        List<String> settings = new ArrayList<>(List.of(
                // Port 0 on this address only, so the port is never one another program holds there.
                "--server.address=127.0.0.1",
                "--server.port=0",
                "--spring.datasource.url=" + url,
                "--spring.datasource.username=" + SERVER.getUsername(),
                "--spring.datasource.password=" + SERVER.getPassword()));
        if (folders.length > 0) {
            settings.add("--spring.flyway.locations=" + Arrays.stream(folders)
                    .map(folder -> "classpath:db/" + folder)
                    .collect(Collectors.joining(",")));
        }
        return settings.toArray(String[]::new);
    }

    /**
     * The same for an application with JPA, with the migrations of one folder: the SQL that
     * Hibernate runs is written to {@link SqlLog}.
     */
    public String[] settings(String folder, String... more) {
        List<String> settings = new ArrayList<>(List.of(connection(folder)));
        settings.add("--spring.jpa.properties.hibernate.session_factory.statement_inspector="
                + SqlLog.class.getName());
        settings.addAll(List.of(more));
        return settings.toArray(String[]::new);
    }

    /** Starts an application on this database, with the migrations of those folders, and stops it. */
    public void start(Class<?> application, String... folders) {
        new SpringApplicationBuilder(application)
                .web(WebApplicationType.NONE)
                .run(connection(folders))
                .close();
    }

    public DataSource dataSource() {
        return new DriverManagerDataSource(url, SERVER.getUsername(), SERVER.getPassword());
    }

    public JdbcClient sql() {
        return JdbcClient.create(dataSource());
    }

    public List<String> columns(String table) {
        return sql().sql("select column_name from information_schema.columns "
                        + "where table_name = ? order by ordinal_position")
                .param(table)
                .query(String.class)
                .list();
    }

    /** A migration file as it is on disk. */
    public record Script(String file, String sql) {

        public static Script of(String path) throws IOException {
            Path file = Path.of("src/main/resources/db", path);
            return new Script(file.getFileName().toString(), Files.readString(file).strip());
        }
    }
}
