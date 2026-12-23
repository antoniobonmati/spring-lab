package springlab.whycsrfexists.buildit;

import org.springframework.http.MediaType;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TransferPage {

    @GetMapping(path = "/transfer", produces = MediaType.TEXT_HTML_VALUE)
    String form(CsrfToken token) {
        return """
                <form method="post" action="/transfer">
                  <input type="hidden" name="%s" value="%s">
                  <input name="amount" value="5">
                  <input name="to" value="ben">
                  <button>Send</button>
                </form>
                """.formatted(token.getParameterName(), token.getToken());
    }

    // Plain text: what somebody typed is never answered as part of a page.
    @PostMapping(path = "/transfer", produces = MediaType.TEXT_PLAIN_VALUE)
    String send(@RequestParam int amount, @RequestParam String to) {
        return "sent " + amount + " to " + to;
    }
}
