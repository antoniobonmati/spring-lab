package springlab.readytorun.stopwithoutlosingwork.async;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import springlab.readytorun.stopwithoutlosingwork.Receipts;

@Component
public class BackgroundReceipts {

    private final Receipts receipts;

    BackgroundReceipts(Receipts receipts) {
        this.receipts = receipts;
    }

    /** The caller does not wait: Spring runs this on its own threads. */
    @Async
    public void write(String order) {
        receipts.write(order);
    }
}
