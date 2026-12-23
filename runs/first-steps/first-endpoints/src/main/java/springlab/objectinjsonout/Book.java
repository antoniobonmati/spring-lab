package springlab.objectinjsonout;

public record Book(int id, String title, int pages) {

    public boolean isLong() {
        return pages > 400;
    }
}
