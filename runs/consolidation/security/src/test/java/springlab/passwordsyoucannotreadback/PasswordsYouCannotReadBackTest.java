package springlab.passwordsyoucannotreadback;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import springlab.Recording;
import springlab.security.Client;

/** Ana and Ben choose the same password, three ways of keeping it. Records what is kept. */
class PasswordsYouCannotReadBackTest {

    /**
     * The shape of what is kept (its random or secret part is never recorded), whether both values
     * are equal, and the answers to the right and to a wrong password.
     */
    record Run(String shape, boolean same, int right, int wrong) {}

    @Test
    void recordsWhatEachWayKeeps() throws Exception {
        Run asTyped = run(AsTyped.class);
        Run sha256 = run(Sha256.class);
        Run bcrypt = run(SpringDefault.class);

        assertThat(asTyped).isEqualTo(new Run("‹the password, as typed›", true, 200, 401));
        assertThat(sha256).isEqualTo(new Run("‹64 hex digits›", true, 200, 401));
        assertThat(bcrypt)
                .isEqualTo(new Run("{bcrypt}$2a$10$‹53 characters›", false, 200, 401));

        Map<String, Object> runs = new LinkedHashMap<>();
        runs.put("asTyped", asTyped);
        runs.put("sha256", sha256);
        runs.put("bcrypt", bcrypt);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("asTyped", Recording.source(AsTyped.class));
        recording.put("sha256", Recording.source(Sha256.class));
        recording.put("bcrypt", Recording.source(SpringDefault.class));
        recording.put("accounts", Recording.source(Accounts.class));
        recording.put("signIn",
                Recording.source(springlab.passwordsyoucannotreadback.buildit.SignIn.class));
        recording.put("meController",
                Recording.source(springlab.passwordsyoucannotreadback.buildit.MeController.class));
        Recording.save("passwords-you-cannot-read-back", recording);
    }

    private static Run run(Class<?> encoder) throws Exception {
        // Made up here, different on every run, and written nowhere.
        String password = UUID.randomUUID().toString();
        try (var app = Client.start(ShopApp.class, encoder)) {
            var accounts = app.getBean(Accounts.class);
            accounts.register("ana", password);
            accounts.register("ben", password);

            return new Run(
                    shape(accounts.stored("ana"), password),
                    accounts.stored("ana").equals(accounts.stored("ben")),
                    Client.send(app, "GET", "/me", "Authorization", Client.basic("ana", password))
                            .statusCode(),
                    Client.send(app, "GET", "/me", "Authorization",
                                    Client.basic("ana", password + "x"))
                            .statusCode());
        }
    }

    private static String shape(String stored, String password) {
        if (stored.equals(password)) {
            return "‹the password, as typed›";
        }
        return stored
                .replaceFirst("^[0-9a-f]{64}$", "‹64 hex digits›")
                .replaceFirst("(?<=^\\{bcrypt}\\$2a\\$10\\$)[./A-Za-z0-9]{53}$", "‹53 characters›");
    }
}
