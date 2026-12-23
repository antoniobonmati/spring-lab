package springlab.whoownstherelation.buildit;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ReviewController {

    private final ReviewService reviews;

    ReviewController(ReviewService reviews) {
        this.reviews = reviews;
    }

    @PostMapping("/books/{id}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    void review(@PathVariable long id, @RequestParam String text) {
        reviews.review(id, text);
    }

    @GetMapping("/books/{id}/reviews")
    List<String> reviews(@PathVariable long id) {
        return reviews.reviews(id);
    }
}
