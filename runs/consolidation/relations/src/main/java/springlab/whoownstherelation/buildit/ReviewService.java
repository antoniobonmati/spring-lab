package springlab.whoownstherelation.buildit;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReviewService {

    private final BookRepository books;

    ReviewService(BookRepository books) {
        this.books = books;
    }

    @Transactional
    public void review(long bookId, String text) {
        books.findById(bookId).orElseThrow().addReview(text);
    }

    @Transactional(readOnly = true)
    public List<String> reviews(long bookId) {
        return books.findById(bookId).orElseThrow()
                .getReviews()
                .stream()
                .map(Review::getText)
                .toList();
    }
}
