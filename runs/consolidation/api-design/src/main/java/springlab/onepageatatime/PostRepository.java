package springlab.onepageatatime;

import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PostRepository extends JpaRepository<Post, Long> {

    List<Post> findAllBy(Pageable page);

    List<Post> findFirst3ByOrderByIdDesc();

    List<Post> findFirst3ByIdLessThanOrderByIdDesc(long id);
}
