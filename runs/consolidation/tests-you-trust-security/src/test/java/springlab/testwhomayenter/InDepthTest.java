package springlab.testwhomayenter;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Base64;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.web.client.RestClient;
import springlab.testing.VisitorTests;
import springlab.testwhomayenter.kept.LibraryApplication;

/** What "In depth" says about testing rules. */
class InDepthTest {

    @Test
    void aMockUserNeedsNoAccountAndNobodySignedInGets401() {
        assertThat(VisitorTests.run(springlab.testwhomayenter.kept.probe.AccountProbe.class))
                .allSatisfy(result -> assertThat(result.failure()).isEmpty());
    }

    @Test
    void theWebSliceLeavesTheRulesOutUnlessYouImportThem() {
        for (Class<?> probe : new Class<?>[] {
            springlab.testwhomayenter.kept.probe.SliceProbe.class,
            springlab.testwhomayenter.kept.probe.ImportedSliceProbe.class
        }) {
            assertThat(VisitorTests.run(probe))
                    .allSatisfy(result -> assertThat(result.failure()).isEmpty());
        }
    }

    @Test
    void anAdminsRealDeleteWithoutATokenIsRefused() {
        String password = UUID.randomUUID().toString();
        try (var app = new SpringApplicationBuilder(LibraryApplication.class)
                .web(WebApplicationType.SERVLET)
                .run("--server.address=127.0.0.1", "--server.port=0",
                        "--spring.security.user.name=ana",
                        "--spring.security.user.password=" + password,
                        "--spring.security.user.roles=ADMIN")) {
            var client = RestClient.create("http://127.0.0.1:"
                    + app.getEnvironment().getProperty("local.server.port"));
            String basic = "Basic " + Base64.getEncoder()
                    .encodeToString(("ana:" + password).getBytes());
            int status = client.delete()
                    .uri("/books/1")
                    .header("Authorization", basic)
                    .exchange((request, response) -> response.getStatusCode().value());
            // The token is checked before the password is even looked at, so this is a 401.
            assertThat(status).isEqualTo(401);
        }
    }
}
