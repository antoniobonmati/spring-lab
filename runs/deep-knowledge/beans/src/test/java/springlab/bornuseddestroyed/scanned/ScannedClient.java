package springlab.bornuseddestroyed.scanned;

import org.springframework.stereotype.Component;

/** Found by component scanning, with a close() and nothing else. */
@Component
public class ScannedClient {

    private boolean closed;

    public void close() {
        closed = true;
    }

    public boolean isClosed() {
        return closed;
    }
}
