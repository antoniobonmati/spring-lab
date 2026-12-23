package springlab.itrantwice;

/** Sends the nightly report. Once it is sent, it cannot be taken back. */
public interface ReportMail {

    void send();
}
