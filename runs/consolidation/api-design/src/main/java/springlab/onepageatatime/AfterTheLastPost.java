package springlab.onepageatatime;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AfterTheLastPost {

    private final PostRepository posts;

    AfterTheLastPost(PostRepository posts) {
        this.posts = posts;
    }

    // Newest first, so the posts after the last one you got have smaller ids.
    @GetMapping("/posts")
    List<Post> posts(@RequestParam(required = false) Long before) {
        return before == null
                ? posts.findFirst3ByOrderByIdDesc()
                : posts.findFirst3ByIdLessThanOrderByIdDesc(before);
    }
}
