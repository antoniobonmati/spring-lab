package springlab.howmanyconnections;

public interface Quotes {

    record Quote(int price, int days) {}

    Quote quote(String item);
}
