package springlab.whowaitsforwhom;

/** How the first transaction comes to hold the author's row. */
public enum Hold {
    UPDATE,
    FOR_UPDATE,
    PESSIMISTIC_WRITE
}
