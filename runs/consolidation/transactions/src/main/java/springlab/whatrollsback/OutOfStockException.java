package springlab.whatrollsback;

/** A checked exception: it extends Exception, not RuntimeException. */
public class OutOfStockException extends Exception {

    public OutOfStockException(String product) {
        super("No " + product + " left");
    }
}
