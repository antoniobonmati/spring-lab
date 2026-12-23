package springlab.objectinjsonout.buildit;

public record Book(int id, String title, int pages) {

    public String getShelf() {
        return title.substring(0, 1);
    }
}
