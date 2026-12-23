package springlab.afterthecommit;

/** Published inside the transaction; the listener gets it after the commit. */
public record OrderPlaced(String item) {}
