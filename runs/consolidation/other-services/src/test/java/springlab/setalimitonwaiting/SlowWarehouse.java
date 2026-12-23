package springlab.setalimitonwaiting;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import springlab.otherservices.OtherSide;

/** A warehouse that takes requests and says nothing until the test lets it go. */
final class SlowWarehouse implements AutoCloseable {

    private final Semaphore arrived = new Semaphore(0);
    private final Semaphore answered = new Semaphore(0);
    private final CountDownLatch silence = new CountDownLatch(1);

    private final OtherSide server = OtherSide.start(exchange -> {
        arrived.release();
        await(silence);
        answered.release();
        return new OtherSide.Reply(200, "{\"product\":1,\"left\":4}");
    });

    String url() {
        return server.url();
    }

    /** Waits until this many more requests are here. */
    void awaitArrived(int requests) throws InterruptedException {
        acquire(arrived, requests);
    }

    /** Waits until this many more requests have been worked on to the end. */
    void awaitAnswered(int requests) throws InterruptedException {
        acquire(answered, requests);
    }

    void letGo() {
        silence.countDown();
    }

    @Override
    public void close() {
        letGo();
        server.close();
    }

    private static void acquire(Semaphore semaphore, int permits) throws InterruptedException {
        if (!semaphore.tryAcquire(permits, 20, TimeUnit.SECONDS)) {
            throw new AssertionError("The requests never reached the warehouse");
        }
    }

    private static void await(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
