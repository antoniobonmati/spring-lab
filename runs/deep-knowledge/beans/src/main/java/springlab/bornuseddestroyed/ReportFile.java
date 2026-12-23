package springlab.bornuseddestroyed;

/** Stands for a file, a socket or a pool that somebody else still uses. */
public class ReportFile {

    public void close() {
        System.out.println("closed");
    }
}
