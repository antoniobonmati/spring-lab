package springlab.askwithamethodname.words;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookRepository extends JpaRepository<Book, Long> {

    List<Book> findByTitleIgnoreCase(String title);

    boolean existsByTitle(String title);

    long countByTitleStartingWith(String start);
}
