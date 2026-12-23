package springlab.onepageatatime;

import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ByPageNumber {

    private final PostRepository posts;

    ByPageNumber(PostRepository posts) {
        this.posts = posts;
    }

    // Pages count from 0: ?page=1 is the second.
    @GetMapping("/posts")
    List<Post> posts(
            @PageableDefault(size = 3, sort = "id",
                    direction = Sort.Direction.DESC)
            Pageable page) {
        return posts.findAllBy(page);
    }
}
