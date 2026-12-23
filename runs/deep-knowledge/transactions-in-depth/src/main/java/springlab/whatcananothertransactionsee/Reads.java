package springlab.whatcananothertransactionsee;

/** What the two reads of one transaction gave. */
public record Reads(int first, int second) {}
