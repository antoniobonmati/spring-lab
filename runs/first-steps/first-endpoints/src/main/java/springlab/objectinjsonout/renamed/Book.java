package springlab.objectinjsonout.renamed;

public record Book(int id, String title, int pages) {

    public boolean longRead() {
        return pages > 400;
    }
}
