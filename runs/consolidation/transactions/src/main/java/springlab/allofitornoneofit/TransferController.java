package springlab.allofitornoneofit;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TransferController {

    private final Transfers transfers;

    TransferController(Transfers transfers) {
        this.transfers = transfers;
    }

    @PostMapping("/transfers")
    void send(
            @RequestParam String from,
            @RequestParam String to,
            @RequestParam int amount) {
        transfers.send(from, to, amount);
    }
}
