package springlab.saveandsendtogether;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.IntSupplier;
import springlab.testing.OtherService;

/** The warehouse's queue, outside the shop: it keeps every message it is given. */
final class FakeWarehouse implements AutoCloseable {

    final List<String> messages = new CopyOnWriteArrayList<>();

    /** Run when a message has arrived and before the shop is answered; gives the status to answer. */
    volatile IntSupplier onMessage = () -> 202;

    private final OtherService server = new OtherService((path, body) -> {
        messages.add(body);
        return new OtherService.Reply(onMessage.getAsInt(), "");
    });

    String url() {
        return server.url();
    }

    @Override
    public void close() {
        server.close();
    }
}
