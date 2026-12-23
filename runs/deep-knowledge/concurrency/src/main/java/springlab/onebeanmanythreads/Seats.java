package springlab.onebeanmanythreads;

/** The last seats of a concert. One bean of this serves every thread of the application. */
public interface Seats {

    /** Whether this person got a seat. */
    boolean book(String who);
}
