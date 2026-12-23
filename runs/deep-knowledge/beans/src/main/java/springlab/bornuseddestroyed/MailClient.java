package springlab.bornuseddestroyed;

/** From a library: nothing of Spring in it. */
public class MailClient {

    private final Calls calls;

    public MailClient(Calls calls) {
        this.calls = calls;
        calls.add("constructor");
    }

    public void send(String text) {
        calls.add("send()");
    }

    public void close() {
        calls.add("close()");
    }

    public void shutdown() {
        calls.add("shutdown()");
    }

    public void stop() {
        calls.add("stop()");
    }
}
