package springlab.testwhomayenter;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.DispatcherType;
import java.util.Base64;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.client.RestClient;
import springlab.testing.VisitorTests;
import springlab.testwhomayenter.kept.BookController;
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

    /** The lesson's rules with one more line: the error dispatch is let through. */
    @SpringBootConfiguration
    @EnableAutoConfiguration
    @Import(BookController.class)
    static class ErrorsOpen {

        @Bean
        SecurityFilterChain rules(HttpSecurity http) {
            return http
                    .authorizeHttpRequests(requests -> requests
                            .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                            .requestMatchers(HttpMethod.DELETE, "/books/*").hasRole("ADMIN")
                            .anyRequest().authenticated())
                    .httpBasic(Customizer.withDefaults())
                    .build();
        }
    }

    @Test
    void anAdminsRealDeleteWithoutATokenIsRefused() {
        // The token is checked before the password is even looked at. The refusal is a 403, but
        // with /error closed too, the dispatch that writes its answer is refused as nobody's: 401.
        assertThat(anasDeleteWithoutAToken(LibraryApplication.class)).isEqualTo(401);
        assertThat(anasDeleteWithoutAToken(ErrorsOpen.class)).isEqualTo(403);
    }

    private static int anasDeleteWithoutAToken(Class<?> application) {
        String password = UUID.randomUUID().toString();
        try (var app = new SpringApplicationBuilder(application)
                .web(WebApplicationType.SERVLET)
                .run("--server.address=127.0.0.1", "--server.port=0",
                        "--spring.security.user.name=ana",
                        "--spring.security.user.password=" + password,
                        "--spring.security.user.roles=ADMIN")) {
            var client = RestClient.create("http://127.0.0.1:"
                    + app.getEnvironment().getProperty("local.server.port"));
            String basic = "Basic " + Base64.getEncoder()
                    .encodeToString(("ana:" + password).getBytes());
            return client.delete()
                    .uri("/books/1")
                    .header("Authorization", basic)
                    .exchange((request, response) -> response.getStatusCode().value());
        }
    }
}
