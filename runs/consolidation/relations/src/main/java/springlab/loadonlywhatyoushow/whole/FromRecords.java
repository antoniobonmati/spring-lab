package springlab.loadonlywhatyoushow.whole;

import java.util.List;
import org.springframework.stereotype.Service;
import springlab.loadonlywhatyoushow.TitleList;

@Service
public class FromRecords implements TitleList {

    private final ArticleRepository articles;

    FromRecords(ArticleRepository articles) {
        this.articles = articles;
    }

    @Override
    public List<String> titles() {
        return articles.findAllByOrderById()
                .stream()
                .map(ArticleTitle::title)
                .toList();
    }
}
