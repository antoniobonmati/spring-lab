package springlab.oneplaceforerrors.buildit;

public class BookNotFoundException extends RuntimeException {

    public BookNotFoundException(int id) {
        super("There is no book " + id);
    }
}
