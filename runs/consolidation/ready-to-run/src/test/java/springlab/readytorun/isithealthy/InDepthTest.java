package springlab.readytorun.isithealthy;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.http.HttpRequest;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** What "In depth" says about what the outside may see. */
class InDepthTest {

    private static final PostgreSQLContainer DATABASE =
            new PostgreSQLContainer("postgres:17.12-alpine");

    @BeforeAll
    static void startTheDatabase() {
        DATABASE.start();
    }

    @AfterAll
    static void stopIt() {
        DATABASE.stop();
    }

    @Test
    void byDefaultOnlyHealthIsThereAndItSaysLittle() {
        try (var app = IsItHealthyTest.start(DATABASE)) {
            for (String path : new String[] {"env", "beans", "loggers", "heapdump", "metrics"}) {
                assertThat(Http.get(app, "/actuator/" + path).statusCode()).as(path).isEqualTo(404);
            }
            assertThat(Http.get(app, "/actuator/health").body())
                    .contains("\"status\":\"UP\"")
                    .doesNotContain("components", "PostgreSQL");
        }
    }

    @Test
    void openingEverythingShowsAndChangesTooMuch() {
        try (var app = IsItHealthyTest.start(
                DATABASE, "--management.endpoints.web.exposure.include=*")) {
            assertThat(Http.get(app, "/actuator/beans").body()).contains("dataSource");
            assertThat(Http.get(app, "/actuator/env").body())
                    .contains("spring.datasource.password", "******")
                    .doesNotContain(DATABASE.getJdbcUrl());
            var quieten = HttpRequest.newBuilder()
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString("{\"configuredLevel\":\"OFF\"}"));
            assertThat(Http.send(app, "local.server.port", quieten, "/actuator/loggers/ROOT")
                    .statusCode()).isEqualTo(204);
            assertThat(Http.get(app, "/actuator/loggers/ROOT").body())
                    .contains("\"configuredLevel\":\"OFF\"");
        }
    }

    @Test
    void detailsSayWhichPartIsDown() {
        try (var app = IsItHealthyTest.start(
                DATABASE, "--management.endpoint.health.show-details=always")) {
            assertThat(Http.get(app, "/actuator/health").body()).contains("\"db\"", "PostgreSQL");
        }
    }

    @Test
    void theEndpointsCanLiveOnAPortOfTheirOwn() {
        try (var app = IsItHealthyTest.start(DATABASE,
                "--management.server.port=0", "--management.server.address=127.0.0.1")) {
            assertThat(Http.send(app, "local.management.port", HttpRequest.newBuilder(),
                    "/actuator/health").statusCode()).isEqualTo(200);
            assertThat(Http.get(app, "/actuator/health").statusCode()).isEqualTo(404);
        }
    }
}
