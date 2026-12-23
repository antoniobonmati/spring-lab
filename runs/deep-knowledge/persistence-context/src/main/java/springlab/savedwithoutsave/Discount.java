package springlab.savedwithoutsave;

/** The price of a product in today's sale: two less. */
public interface Discount {

    int salePrice(long id);
}
