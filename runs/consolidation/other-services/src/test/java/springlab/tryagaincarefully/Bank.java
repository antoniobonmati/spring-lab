package springlab.tryagaincarefully;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import springlab.otherservices.OtherSide;

/**
 * The bank. It takes the money first and answers after, and its first answers get lost on the way:
 * the shop gets a 503 instead. A key it has seen before takes nothing again.
 */
final class Bank implements AutoCloseable {

    /** One request the bank got: its key, whether money moved, and what came back. */
    record Attempt(String idempotencyKey, boolean charged, int answer) {}

    final List<Attempt> attempts = new ArrayList<>();
    private final Set<String> seen = new HashSet<>();
    private final OtherSide server;

    Bank(int answersLost) {
        server = OtherSide.start(exchange -> {
            synchronized (this) {
                String sent = exchange.getRequestHeaders().getFirst("Idempotency-Key");
                boolean charged = sent == null || seen.add(sent);
                int answer = attempts.size() < answersLost ? 503 : 200;
                attempts.add(new Attempt(sent, charged, answer));
                return new OtherSide.Reply(answer, "{}");
            }
        });
    }

    String url() {
        return server.url();
    }

    long charges() {
        return attempts.stream().filter(Attempt::charged).count();
    }

    @Override
    public void close() {
        server.close();
    }
}
