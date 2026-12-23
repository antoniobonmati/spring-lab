package springlab.whycsrfexists;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import springlab.Recording;
import springlab.securityindepth.Browser;

/** A page of another site makes Ana's browser post a transfer to her bank. */
class WhyCsrfExistsTest {

    /** The request of the other site: all that its page can choose. */
    record Forged(String request, String origin, String body) {}

    private static final Forged FORGED =
            new Forged("POST /transfer", "http://evil.example", "amount=50&to=mallory");

    /** What the browser added to it by itself, the bank's status, and Ana's money around it. */
    record Run(String added, int status, int before, int balance) {}

    @Test
    void recordsTheForgedTransferAgainstEachBank() throws Exception {
        Map<String, Map<String, Run>> runs = new LinkedHashMap<>();
        Map<String, Class<?>> banks = new LinkedHashMap<>();
        banks.put("cookie", CookieBank.class);
        banks.put("basic", BasicBank.class);
        banks.put("token", TokenBank.class);
        for (var bank : banks.entrySet()) {
            Map<String, Run> byProtection = new LinkedHashMap<>();
            byProtection.put("off", forge(bank.getValue(), false));
            byProtection.put("on", forge(bank.getValue(), true));
            runs.put(bank.getKey(), byProtection);
        }

        // Unprotected, the money goes whenever the browser says who Ana is without being asked.
        assertThat(runs.get("cookie").get("off")).isEqualTo(new Run("Cookie", 200, 100, 50));
        // No cookie beside the password: that bank set none.
        assertThat(runs.get("basic").get("off")).isEqualTo(new Run("Authorization: Basic", 200, 100, 50));
        assertThat(runs.get("token").get("off")).isEqualTo(new Run("", 401, 100, 100));
        // Protected, the browser still adds the same, and each bank refuses.
        assertThat(runs.get("cookie").get("on")).isEqualTo(new Run("Cookie", 403, 100, 100));
        assertThat(runs.get("basic").get("on")).isEqualTo(new Run("Authorization: Basic", 403, 100, 100));
        assertThat(runs.get("token").get("on")).isEqualTo(new Run("", 403, 100, 100));

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("forged", FORGED);
        recording.put("runs", runs);
        recording.put("account", Recording.source(Account.class));
        recording.put("cookie", Recording.source(CookieBank.class));
        recording.put("basic", Recording.source(BasicBank.class));
        recording.put("token", Recording.source(TokenBank.class));
        recording.put("transferPage", Recording.source(springlab.whycsrfexists.buildit.TransferPage.class));
        recording.put("evil", Files.readString(Path.of("src/main/resources/evil.html")).strip());
        Recording.save("why-csrf-exists", recording);
    }

    private static Run forge(Class<?> bankRules, boolean protection) throws Exception {
        try (var bank = new Bank(bankRules, "--bank.csrf=" + protection);
                var browser = new Browser()) {
            bank.signIn(browser);
            int before = bank.balance(browser);
            // The other page knows the address and the fields, and nothing else.
            var forged = HttpRequest.newBuilder(URI.create(bank.address + "/transfer"))
                    .header("Origin", FORGED.origin())
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(FORGED.body()));
            bank.addByTheBrowser(forged);
            HttpResponse<String> response = browser.send(forged);
            return new Run(credentials(response.request()), response.statusCode(), before, bank.balance(browser));
        }
    }

    /** The proof of who she is that the sent request carried, without its value. */
    private static String credentials(HttpRequest sent) {
        var names = new ArrayList<String>();
        if (sent.headers().firstValue("Cookie").isPresent()) names.add("Cookie");
        sent.headers()
                .firstValue("Authorization")
                .ifPresent(value -> names.add("Authorization: " + value.split(" ")[0]));
        return String.join(", ", names);
    }
}
