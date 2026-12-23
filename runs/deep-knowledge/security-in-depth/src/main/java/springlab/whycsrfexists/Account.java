package springlab.whycsrfexists;

import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class Account {

    private final AtomicInteger euros = new AtomicInteger(100); // Ana's

    @GetMapping("/balance")
    int balance() {
        return euros.get();
    }

    @PostMapping(path = "/transfer", produces = MediaType.TEXT_PLAIN_VALUE) // never HTML from input
    String transfer(@RequestParam int amount, @RequestParam String to) {
        euros.addAndGet(-amount);
        return "sent " + amount + " to " + to;
    }
}
