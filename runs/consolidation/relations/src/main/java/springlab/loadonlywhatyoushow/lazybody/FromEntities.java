package springlab.loadonlywhatyoushow.lazybody;

import java.util.List;
import org.springframework.stereotype.Service;
import springlab.loadonlywhatyoushow.TitleList;

@Service
public class FromEntities implements TitleList {

    private final ArticleRepository articles;

    FromEntities(ArticleRepository articles) {
        this.articles = articles;
    }

    @Override
    public List<String> titles() {
        return articles.findByOrderById()
                .stream()
                .map(Article::getTitle)
                .toList();
    }
}
