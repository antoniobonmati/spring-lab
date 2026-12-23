package springlab.runitlater;

/** Somewhere far away, which takes its time. */
public interface MailServer {

    void deliver(int order);
}
