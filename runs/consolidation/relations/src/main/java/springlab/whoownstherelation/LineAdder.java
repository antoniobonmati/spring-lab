package springlab.whoownstherelation;

public interface LineAdder {

    /** Adds a line, and answers how many lines the order then has in Java. */
    int add(long orderId, String product);
}
