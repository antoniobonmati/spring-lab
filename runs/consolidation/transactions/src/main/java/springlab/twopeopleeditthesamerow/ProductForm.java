package springlab.twopeopleeditthesamerow;

/** What the browser reads, and what it sends back. */
public record ProductForm(String name, int price, Long version) {}
