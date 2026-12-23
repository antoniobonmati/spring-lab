package springlab.twopeopleeditthesamerow;

public interface ProductForms {

    ProductForm open(long id);

    void save(long id, ProductForm form);
}
