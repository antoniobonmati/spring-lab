package springlab.loadonlywhatyoushow.buildit;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookRepository extends JpaRepository<Book, Long> {

    List<BookTitle> findAllByOrderByTitle();
}
