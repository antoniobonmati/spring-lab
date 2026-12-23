package springlab.onerowoneobject;

/** The price at the first read and at the second, and whether both reads gave one object. */
public record Seen(int first, int again, boolean sameObject) {}
