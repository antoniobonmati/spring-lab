package springlab.whatcananothertransactionsee;

public interface PriceReading {

    /** Reads the price twice in one transaction, running the two pieces of code around them. */
    Reads twice(Runnable beforeFirstRead, Runnable betweenReads);
}
