package springlab.loadonlywhatyoushow.whole;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ArticleRepository extends JpaRepository<Article, Long> {

    List<Article> findByOrderById();

    List<ArticleTitle> findAllByOrderById();
}
