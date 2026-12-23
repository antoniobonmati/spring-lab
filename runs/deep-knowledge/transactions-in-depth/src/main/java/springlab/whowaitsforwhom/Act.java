package springlab.whowaitsforwhom;

/** What the second transaction does while the first is still open. */
public enum Act {
    READ,
    UPDATE,
    INSERT_BOOK
}
