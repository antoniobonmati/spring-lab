package springlab.allofitornoneofit.buildit;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class LoanController {

    private final LendingService lending;

    LoanController(LendingService lending) {
        this.lending = lending;
    }

    @PostMapping("/loans")
    void lend(@RequestParam long book, @RequestParam String member) {
        lending.lend(book, member);
    }
}
